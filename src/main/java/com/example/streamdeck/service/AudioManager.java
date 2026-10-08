package com.example.streamdeck.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class AudioManager {

    private static final String HELPER_NAME = "AudioManagment.exe";
    private static final ExecutorService AUDIO_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "audio-manager");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicReference<VolumeRequest> pendingVolume = new AtomicReference<>();
    private static final AtomicBoolean volumeWorkerScheduled = new AtomicBoolean();

    private static volatile String targetProcess;
    private static volatile Consumer<String> statusListener = message -> System.err.println(message);
    private static volatile Path cachedHelperPath;

    private AudioManager() {}

    public static String resolveExePath() {
        String configuredPath = System.getProperty("streamdeck.audio.helper");
        if (configuredPath != null && !configuredPath.isBlank()) {
            return configuredPath;
        }

        Path cached = cachedHelperPath;
        if (cached != null && Files.isRegularFile(cached)) return cached.toString();

        try {
            Path codeLocation = Path.of(AudioManager.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path candidate = findHelperNear(codeLocation);
            if (candidate != null) {
                cachedHelperPath = candidate;
                return candidate.toString();
            }

            try (var resource = AudioManager.class.getResourceAsStream("/native/" + HELPER_NAME)) {
                if (resource == null) return null;
                Path destination = Path.of(System.getProperty("user.home"), ".streamdeck-app",
                        "native", HELPER_NAME);
                Files.createDirectories(destination.getParent());
                Path temporary = destination.resolveSibling(HELPER_NAME + ".tmp");
                Files.copy(resource, temporary, StandardCopyOption.REPLACE_EXISTING);
                try {
                    Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicMoveUnavailable) {
                    Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
                }
                cachedHelperPath = destination;
                return destination.toString();
            }
        } catch (IOException | URISyntaxException e) {
            report("Audio-Hilfsprogramm konnte nicht gefunden oder bereitgestellt werden: "
                    + e.getMessage());
            return null;
        }
    }

    private static Path findHelperNear(Path location) {
        Path current = Files.isDirectory(location) ? location : location.getParent();
        for (int depth = 0; current != null && depth < 5; depth++, current = current.getParent()) {
            Path candidate = current.resolve("native").resolve(HELPER_NAME);
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return null;
    }

    public static void setStatusListener(Consumer<String> listener) {
        statusListener = listener == null ? message -> System.err.println(message) : listener;
    }

    private static void report(String message) {
        statusListener.accept(message);
    }

    public static void setTargetProcess(String processName) {
        targetProcess = processName == null || processName.isBlank()
                ? null : processName.trim();
    }

    public static String getTargetProcess() {
        return targetProcess;
    }

    /** Schedules the latest requested volume without blocking the JavaFX thread. */
    public static void setVolume(double volume) {
        if (!Double.isFinite(volume) || volume < 0 || volume > 1) {
            report("Lautstärkewert muss zwischen 0 und 1 liegen.");
            return;
        }
        String process = targetProcess;
        if (process == null) return;

        pendingVolume.set(new VolumeRequest(process, volume));
        scheduleVolumeWorker();
    }

    private static void scheduleVolumeWorker() {
        if (volumeWorkerScheduled.compareAndSet(false, true)) {
            AUDIO_EXECUTOR.execute(AudioManager::drainVolumeRequests);
        }
    }

    private static void drainVolumeRequests() {
        try {
            VolumeRequest request;
            while ((request = pendingVolume.getAndSet(null)) != null) {
                applyVolume(request);
            }
        } finally {
            volumeWorkerScheduled.set(false);
            if (pendingVolume.get() != null) scheduleVolumeWorker();
        }
    }

    private static void applyVolume(VolumeRequest request) {
        String helperPath = resolveExePath();
        if (helperPath == null || !Files.isRegularFile(Path.of(helperPath))) {
            report("Audio-Hilfsprogramm fehlt. Erwarteter Pfad: " + helperPath);
            return;
        }

        Process process = null;
        try {
            process = new ProcessBuilder(helperPath, request.processName,
                    String.valueOf(request.volume))
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                report("Audio-Hilfsprogramm reagiert nicht.");
            } else if (process.exitValue() != 0) {
                report("Audio-Hilfsprogramm meldete Fehler (Code "
                        + process.exitValue() + ").");
            }
        } catch (IOException e) {
            report("Audio-Lautstärke konnte nicht gesetzt werden: " + e.getMessage());
        } catch (InterruptedException e) {
            if (process != null) process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
    }

    /** Lists apps with active audio sessions; call from a background thread. */
    public static List<String> listAudioProcesses() throws IOException, InterruptedException {
        String helperPath = resolveExePath();
        if (helperPath == null || !Files.isRegularFile(Path.of(helperPath))) {
            throw new IOException("Audio-Hilfsprogramm wurde nicht gefunden.");
        }

        Process process = new ProcessBuilder(helperPath, "--list")
                .redirectErrorStream(true)
                .start();
        CompletableFuture<List<String>> output = CompletableFuture.supplyAsync(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                return reader.lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        if (!process.waitFor(Duration.ofSeconds(5).toMillis(), TimeUnit.MILLISECONDS)) {
            process.destroyForcibly();
            output.cancel(true);
            throw new IOException("Auflistung der Audio-Apps hat zu lange gedauert.");
        }
        if (process.exitValue() != 0) {
            throw new IOException("Audio-Hilfsprogramm meldete Fehler (Code "
                    + process.exitValue() + ").");
        }
        try {
            return output.get(1, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            throw new IOException("Ausgabe der Audio-App-Liste konnte nicht gelesen werden.", e);
        } catch (java.util.concurrent.TimeoutException e) {
            throw new IOException("Audio-App-Liste wurde nicht rechtzeitig abgeschlossen.", e);
        }
    }

    private record VolumeRequest(String processName, double volume) {}
}

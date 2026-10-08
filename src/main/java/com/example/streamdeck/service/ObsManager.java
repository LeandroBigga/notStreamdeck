package com.example.streamdeck.service;

import io.obswebsocket.community.client.OBSRemoteController;
import io.obswebsocket.community.client.message.request.scenes.SetCurrentProgramSceneRequest;
import io.obswebsocket.community.client.message.response.scenes.GetSceneListResponse;
import io.obswebsocket.community.client.message.response.scenes.SetCurrentProgramSceneResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class ObsManager {

    private static final ObsManager INSTANCE = new ObsManager();

    private final Object lock = new Object();
    private final List<PendingAction> pendingActions = new ArrayList<>();
    private volatile Consumer<String> statusListener = message -> System.err.println(message);
    private volatile OBSRemoteController controller;
    private volatile boolean connected;

    private ObsManager() {}

    public static ObsManager getInstance() {
        return INSTANCE;
    }

    public void setStatusListener(Consumer<String> listener) {
        statusListener = listener == null ? message -> System.err.println(message) : listener;
    }

    public void connect(String host, int port, String password) {
        if (host == null || host.isBlank() || port < 1 || port > 65535) {
            report("OBS-Verbindung: Host oder Port ist ungültig.");
            return;
        }

        synchronized (lock) {
            if (connected || controller != null) return;
            report("Verbinde mit OBS …");
            try {
                controller = OBSRemoteController.builder()
                        .host(host.trim())
                        .port(port)
                        .password(password == null ? "" : password)
                        .lifecycle()
                        .onReady(this::handleReady)
                        .onClose(this::handleClose)
                        .and()
                        .build();
                controller.connect();
            } catch (RuntimeException e) {
                controller = null;
                connected = false;
                failPending("OBS-Verbindung fehlgeschlagen: " + safeMessage(e));
            }
        }
    }

    private void handleReady() {
        List<PendingAction> actions;
        synchronized (lock) {
            connected = true;
            actions = new ArrayList<>(pendingActions);
            pendingActions.clear();
        }
        report("OBS verbunden.");
        for (PendingAction pending : actions) runSafely(pending.action());
    }

    private void handleClose(Object closeEvent) {
        connected = false;
        synchronized (lock) {
            controller = null;
        }
        failPending("OBS-Verbindung geschlossen: " + closeEvent);
    }

    public boolean isConnected() {
        return connected;
    }

    public void runWhenReady(Runnable action) {
        runWhenReady(action, message -> report(message));
    }

    public void runWhenReady(Runnable action, Consumer<String> onFailure) {
        if (action == null) return;
        synchronized (lock) {
            if (connected) {
                runSafely(action);
            } else if (controller == null) {
                onFailure.accept("Keine OBS-Verbindung aktiv.");
            } else {
                pendingActions.add(new PendingAction(action, onFailure));
            }
        }
    }

    public void switchScene(String sceneName) {
        if (sceneName == null || sceneName.isBlank()) {
            report("OBS-Szenenwechsel abgebrochen: Szenenname fehlt.");
            return;
        }
        if (!connected || controller == null) {
            ObsConfig config = ObsConfig.load();
            if (config.getPassword().isBlank()) {
                report("OBS-Verbindung ist nicht eingerichtet.");
                return;
            }
            connect(config.getHost(), config.getPort(), config.getPassword());
            runWhenReady(() -> sendSceneSwitch(sceneName),
                    message -> report("OBS-Szenenwechsel abgebrochen: " + message));
            return;
        }

        sendSceneSwitch(sceneName);
    }

    private void sendSceneSwitch(String sceneName) {
        if (!connected || controller == null) {
            report("OBS nicht verbunden. Szenenwechsel nicht ausgeführt.");
            return;
        }
        try {
            controller.sendRequest(
                    SetCurrentProgramSceneRequest.builder().sceneName(sceneName).build(),
                    (SetCurrentProgramSceneResponse response) -> {
                        if (response.isSuccessful()) report("OBS-Szene gewechselt: " + sceneName);
                        else report("OBS-Szenenwechsel fehlgeschlagen: " + response);
                    }
            );
        } catch (RuntimeException e) {
            report("OBS-Szenenwechsel fehlgeschlagen: " + safeMessage(e));
        }
    }

    public void getSceneNames(Consumer<List<String>> callback,
                              Consumer<String> onFailure) {
        if (!connected || controller == null) {
            onFailure.accept("Keine OBS-Verbindung aktiv.");
            return;
        }

        try {
            controller.getSceneList((GetSceneListResponse response) -> {
                if (response.isSuccessful()) {
                    callback.accept(response.getScenes().stream()
                            .map(scene -> scene.getSceneName())
                            .toList());
                } else {
                    onFailure.accept("OBS konnte die Szenenliste nicht abrufen: " + response);
                }
            });
        } catch (RuntimeException e) {
            onFailure.accept("OBS konnte die Szenenliste nicht abrufen: " + safeMessage(e));
        }
    }

    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            report("OBS-Aktion fehlgeschlagen: " + safeMessage(e));
        }
    }

    private void failPending(String message) {
        List<PendingAction> failed;
        synchronized (lock) {
            failed = new ArrayList<>(pendingActions);
            pendingActions.clear();
        }
        report(message);
        for (PendingAction pending : failed) {
            try {
                pending.onFailure().accept(message);
            } catch (RuntimeException e) {
                report("OBS-Fehlerrückmeldung fehlgeschlagen: " + safeMessage(e));
            }
        }
    }

    private void report(String message) {
        statusListener.accept(message);
    }

    private static String safeMessage(Throwable error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    private record PendingAction(Runnable action, Consumer<String> onFailure) {}
}

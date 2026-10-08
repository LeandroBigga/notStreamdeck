package com.example.streamdeck.service;

import com.fazecast.jSerialComm.SerialPort;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Owns the Pico serial connection and reconnects when the device is absent. */
public final class PicoSerialService implements AutoCloseable {

    private static final int BAUD_RATE = 115200;
    private static final long RETRY_DELAY_MILLIS = 2000;
    private static final Pattern SLIDER_MESSAGE = Pattern.compile("SLIDER:(\\d{1,3})%?");
    private static final Pattern BUTTON_MESSAGE = Pattern.compile("BUTTON:(\\d{1,2})_(DOWN|UP)");

    private final String portName;
    private final IntConsumer sliderListener;
    private final BiConsumer<Integer, Boolean> buttonListener;
    private final Consumer<String> statusListener;
    private volatile boolean running;
    private volatile SerialPort activePort;
    private Thread worker;

    public PicoSerialService(String portName,
                             IntConsumer sliderListener,
                             BiConsumer<Integer, Boolean> buttonListener,
                             Consumer<String> statusListener) {
        if (portName == null || portName.isBlank()) {
            throw new IllegalArgumentException("A serial port name is required");
        }
        this.portName = portName;
        this.sliderListener = sliderListener;
        this.buttonListener = buttonListener;
        this.statusListener = statusListener;
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        worker = new Thread(this::runConnectionLoop, "pico-serial-reader");
        worker.setDaemon(true);
        worker.start();
    }

    private void runConnectionLoop() {
        while (running) {
            SerialPort port = SerialPort.getCommPort(portName);
            port.setBaudRate(BAUD_RATE);
            // An idle timeout is reported as an IOException by jSerialComm and
            // was incorrectly treated as a lost connection. Wait for the next byte.
            port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 0, 0);

            if (!port.openPort()) {
                publishStatus("Pico nicht verbunden · " + portName + " · neuer Versuch …");
                pauseBeforeRetry();
                continue;
            }

            activePort = port;
            publishStatus("Pico verbunden · " + portName);
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(port.getInputStream(), StandardCharsets.UTF_8))) {
                while (running && port.isOpen()) {
                    String line = reader.readLine();
                    if (line == null) break;
                    handleLine(line.trim());
                }
            } catch (Exception e) {
                if (running) {
                    publishStatus("Pico-Verbindung unterbrochen · neuer Versuch …");
                }
            } finally {
                activePort = null;
                if (port.isOpen()) port.closePort();
            }

            if (running) pauseBeforeRetry();
        }
    }

    private void handleLine(String line) {
        Matcher slider = SLIDER_MESSAGE.matcher(line);
        if (slider.matches()) {
            int value = Integer.parseInt(slider.group(1));
            if (value <= 100 && sliderListener != null) sliderListener.accept(value);
            return;
        }

        Matcher button = BUTTON_MESSAGE.matcher(line);
        if (button.matches()) {
            int id = Integer.parseInt(button.group(1));
            if (id >= 1 && id <= 12 && buttonListener != null) {
                buttonListener.accept(id, "DOWN".equals(button.group(2)));
            }
        }
    }

    private void publishStatus(String status) {
        if (statusListener != null) statusListener.accept(status);
    }

    private void pauseBeforeRetry() {
        try {
            Thread.sleep(RETRY_DELAY_MILLIS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public synchronized void close() {
        running = false;
        if (worker != null) worker.interrupt();
        SerialPort port = activePort;
        if (port != null && port.isOpen()) port.closePort();
    }
}

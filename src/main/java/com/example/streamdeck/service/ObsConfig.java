package com.example.streamdeck.service;

import java.io.*;
import java.nio.file.Files;
import java.util.Properties;

public class ObsConfig {

    //private static final String FILE_PATH = "obs-config.properties";

    private final String host;
    private final int port;
    private final String password;

    public ObsConfig(String host, int port, String password) {
        this.host = host;
        this.port = port;
        this.password = password;
    }

    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getPassword() { return password; }

    private static final String CONFIG_DIR = System.getProperty("user.home") + File.separator + ".streamdeck-app";
    private static final String FILE_PATH = CONFIG_DIR + File.separator + "obs-config.properties";

    // ... Rest der Felder ...

    public boolean save() {
        if (host == null || host.isBlank() || port < 1 || port > 65535) return false;

        Properties props = new Properties();
        props.setProperty("host", host);
        props.setProperty("port", Integer.toString(port));
        props.setProperty("password", password == null ? "" : password);

        try {
            Files.createDirectories(new File(CONFIG_DIR).toPath());
        } catch (IOException e) {
            return false;
        }
        try (OutputStream out = new FileOutputStream(FILE_PATH)) {
            props.store(out, "OBS WebSocket Verbindung");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static ObsConfig load() {
        Properties props = new Properties();
        File file = new File(FILE_PATH);

        if (!file.exists()) {
            return new ObsConfig("localhost", 4455, "");
        }

        try (InputStream in = new FileInputStream(file)) {
            props.load(in);
            return new ObsConfig(
                    props.getProperty("host", "localhost"),
                    Integer.parseInt(props.getProperty("port", "4455")),
                    props.getProperty("password", "")
            );
        } catch (IOException | NumberFormatException e) {
            return new ObsConfig("localhost", 4455, "");
        }
    }
}

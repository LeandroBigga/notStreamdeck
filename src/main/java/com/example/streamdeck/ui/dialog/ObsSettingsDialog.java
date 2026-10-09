package com.example.streamdeck.ui.dialog;

import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.action.ui.component.Theme;
import com.example.streamdeck.service.ObsConfig;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ObsSettingsDialog {

    public static void open(Runnable onSaved) {

        Stage stage = new Stage();
        stage.initOwner(StreamDeckApplication.getMainStage());   // NEU
        stage.setAlwaysOnTop(true);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("OBS Verbindung einrichten");

        ObsConfig current = ObsConfig.load();

        TextField hostField = new TextField(current.getHost());
        hostField.setPromptText("Host (z.B. localhost)");

        TextField portField = new TextField(String.valueOf(current.getPort()));
        portField.setPromptText("Port (Standard 4455)");

        PasswordField passwordField = new PasswordField();
        passwordField.setText(current.getPassword());
        passwordField.setPromptText("WebSocket Passwort");

        Button save = new Button("Speichern");
        save.setMaxWidth(Double.MAX_VALUE);
        Label errorLabel = new Label();

        save.setOnAction(e -> {
            int port;
            try {
                port = Integer.parseInt(portField.getText().trim());
            } catch (NumberFormatException ex) {
                errorLabel.setText("Bitte einen gültigen Port eingeben.");
                return;
            }

            if (hostField.getText().isBlank() || port < 1 || port > 65535) {
                errorLabel.setText("Host und Port müssen gültig sein.");
                return;
            }
            ObsConfig config = new ObsConfig(hostField.getText().trim(), port, passwordField.getText());
            if (!config.save()) {
                errorLabel.setText("OBS-Einstellungen konnten nicht gespeichert werden.");
                return;
            }

            stage.close();
            if (onSaved != null) onSaved.run();
        });

        VBox layout = new VBox(10, hostField, portField, passwordField, errorLabel, save);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #121212;");

        Scene scene = new Scene(layout, 300, 220);
        Theme.apply(scene);
        stage.setScene(scene);
        stage.show();
    }
}

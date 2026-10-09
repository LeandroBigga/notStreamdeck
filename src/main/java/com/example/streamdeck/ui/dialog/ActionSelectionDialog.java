package com.example.streamdeck.ui.dialog;

import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.action.ui.component.StreamButton;
import com.example.streamdeck.action.ui.component.Theme;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ActionSelectionDialog {

    public static void open(StreamButton button) {

        open(button, null);
    }

    public static void open(StreamButton button, String currentIconPath) {

        Stage stage = new Stage();
        stage.initOwner(StreamDeckApplication.getMainStage());   // NEU
        stage.setAlwaysOnTop(true);                          // NEU
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Aktion auswählen");

        final String[] selectedIcon = {currentIconPath};

        Button chooseIconBtn = new Button("Icon wählen");
        Button openAppBtn = new Button("App öffnen");
        Button volumeBtn = new Button("App Lautstärke");
        Button soundBtn = new Button("Soundboard Sound");
        Button spotifyBtn = new Button("Spotify Steuerung");

        chooseIconBtn.setMaxWidth(Double.MAX_VALUE);
        openAppBtn.setMaxWidth(Double.MAX_VALUE);
        volumeBtn.setMaxWidth(Double.MAX_VALUE);
        soundBtn.setMaxWidth(Double.MAX_VALUE);
        spotifyBtn.setMaxWidth(Double.MAX_VALUE);

        // Icon wählen (Galerie ODER eigene Datei)
        chooseIconBtn.setOnAction(e -> {
            IconPickerDialog.open(iconPath -> {
                selectedIcon[0] = iconPath;
                chooseIconBtn.setText("Icon gewählt ✅");
            });
        });

        // App öffnen
        openAppBtn.setOnAction(e -> {
            AppOpenDialog.open(button); // neue OpenAppAction wird erstellt
            stage.close();
        });

        // App Lautstärke
        volumeBtn.setOnAction(e -> {
            AppSelectionDialog.open(button, selectedIcon[0]);
            stage.close();
        });

        // Soundboard Sound
        soundBtn.setOnAction(e -> {
            SoundSelectionDialog.open(button, selectedIcon[0]);
            stage.close();
        });

        // Spotify Steuerung
        spotifyBtn.setOnAction(e -> {
            SpotifyActionDialog.open(button, selectedIcon[0]); // Icon jetzt mitgeben
            stage.close();
        });
        Button obsBtn = new Button("OBS Szene wechseln");
        obsBtn.setMaxWidth(Double.MAX_VALUE);

        obsBtn.setOnAction(e -> {
            ObsSceneDialog.open(button, selectedIcon[0]);
            stage.close();
        });
        VBox layout = new VBox(15,
                chooseIconBtn,
                openAppBtn,
                volumeBtn,
                soundBtn,
                spotifyBtn,
                obsBtn
        );

        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #121212;"); // dunkles Theme

        Scene scene = new Scene(layout, 300, 300);
        Theme.apply(scene); // falls du globales Styling hast
        stage.setScene(scene);
        stage.show();
    }
}

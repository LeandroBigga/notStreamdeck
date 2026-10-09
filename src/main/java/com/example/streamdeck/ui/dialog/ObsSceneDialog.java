package com.example.streamdeck.ui.dialog;

import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.action.obs.ObsSceneSwitchAction;
import com.example.streamdeck.action.ui.component.StreamButton;
import com.example.streamdeck.action.ui.component.Theme;
import com.example.streamdeck.model.Menu;
import com.example.streamdeck.service.MenuManager;
import com.example.streamdeck.service.MenuPersistence;
import com.example.streamdeck.service.ObsConfig;
import com.example.streamdeck.service.ObsManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

public class ObsSceneDialog {

    public static void open(StreamButton button, String iconPath) {

        ObsConfig config = ObsConfig.load();

        if (config.getPassword().isBlank()) {
            ObsSettingsDialog.open(() -> open(button, iconPath));
            return;
        }

        if (!ObsManager.getInstance().isConnected()) {
            ObsManager.getInstance().connect(config.getHost(), config.getPort(), config.getPassword());
        }

        Stage stage = new Stage();
        stage.initOwner(StreamDeckApplication.getMainStage());
        stage.setAlwaysOnTop(true);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("OBS Szene wählen");

        ComboBox<String> sceneBox = new ComboBox<>();
        sceneBox.setMaxWidth(Double.MAX_VALUE);
        sceneBox.setPromptText("Lade Szenen...");
        Label status = new Label("Verbinde mit OBS und lade Szenen …");
        Button save = new Button("Speichern");
        save.setMaxWidth(Double.MAX_VALUE);
        save.setDisable(true);

        PauseTransition timeout = new PauseTransition(Duration.seconds(10));
        timeout.setOnFinished(event -> {
            if (stage.isShowing() && sceneBox.getItems().isEmpty()) {
                status.setText("Zeitüberschreitung beim Laden der OBS-Szenen.");
            }
        });
        timeout.play();

        ObsManager.getInstance().runWhenReady(() ->
                ObsManager.getInstance().getSceneNames(scenes -> Platform.runLater(() -> {
                    if (!stage.isShowing()) return;
                    timeout.stop();
                    sceneBox.getItems().setAll(scenes);
                    status.setText(scenes.isEmpty()
                            ? "OBS hat keine Szenen zurückgegeben."
                            : scenes.size() + " Szenen geladen.");
                    save.setDisable(scenes.isEmpty());
                    if (!scenes.isEmpty()) sceneBox.getSelectionModel().selectFirst();
                }), error -> Platform.runLater(() -> {
                    if (!stage.isShowing()) return;
                    timeout.stop();
                    status.setText(error);
                })), error -> Platform.runLater(() -> {
                    if (!stage.isShowing()) return;
                    timeout.stop();
                    status.setText(error);
                }));

        save.setOnAction(e -> {
            String selected = sceneBox.getValue();
            if (selected == null) return;

            ObsSceneSwitchAction action = new ObsSceneSwitchAction(selected, iconPath);

            Menu current = MenuManager.getCurrentMenu();
            current.setItem(button.getId() - 1, action);
            MenuPersistence.save(MenuManager.getRootMenu());

            StreamDeckApplication.refreshUI();

            stage.close();
        });

        VBox layout = new VBox(15, status, sceneBox, save);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #121212;");

        Scene scene = new Scene(layout, 300, 150);
        Theme.apply(scene);
        stage.setScene(scene);
        stage.setOnHidden(event -> timeout.stop());
        stage.show();
    }
}

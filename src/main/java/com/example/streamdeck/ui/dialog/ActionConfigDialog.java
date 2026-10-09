package com.example.streamdeck.ui.dialog;

import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.action.app.AppLaunchAction;
import com.example.streamdeck.action.ui.component.StreamButton;
import com.example.streamdeck.action.ui.component.Theme;
import com.example.streamdeck.action.audio.VolumeAction;
import com.example.streamdeck.model.DeckItem;
import com.example.streamdeck.service.MenuManager;
import com.example.streamdeck.service.MenuPersistence;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ActionConfigDialog {

    public static void open(StreamButton button) {

        Stage stage = new Stage();
        stage.initOwner(StreamDeckApplication.getMainStage());   // NEU
        stage.setAlwaysOnTop(true);                          // NEU
        stage.initModality(Modality.APPLICATION_MODAL);
        VBox root = new VBox(10);

        ComboBox<String> actionType = new ComboBox<>();
        actionType.getItems().addAll("Volume +10", "Volume -10", "Launch App");

        TextField appPath = new TextField();
        appPath.setPromptText("App Path");

        Button save = new Button("Save");

        save.setOnAction(e -> {

            String selected = actionType.getValue();

            if (selected == null) return;

            DeckItem action = switch (selected) {
                case "Volume +10" -> new VolumeAction(10);
                case "Volume -10" -> new VolumeAction(-10);
                case "Launch App" -> new AppLaunchAction(appPath.getText().trim());
                default -> null;
            };

            if (action == null) return;

            MenuManager.getCurrentMenu().setItem(button.getId() - 1, action);
            button.update(action);
            MenuPersistence.save(MenuManager.getRootMenu());

            stage.close();
        });

        root.getChildren().addAll(actionType, appPath, save);
        root.setStyle("-fx-background-color: #121212;");
        Scene scene = new Scene(root, 300, 200);
        Theme.apply(scene);
        stage.setScene(scene);
        stage.show();
    }
}

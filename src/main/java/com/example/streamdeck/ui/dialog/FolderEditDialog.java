package com.example.streamdeck.ui.dialog;

import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.action.ui.component.Theme;
import com.example.streamdeck.model.Folder;
import com.example.streamdeck.service.MenuManager;
import com.example.streamdeck.service.MenuPersistence;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class FolderEditDialog {

    public static void open(Folder folder) {
        Stage stage = new Stage();
        stage.initOwner(StreamDeckApplication.getMainStage());
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Ordner bearbeiten");

        TextField nameField = new TextField(folder.getLabel());
        Button chooseIcon = new Button("Icon ändern");
        Button save = new Button("Speichern");
        Label error = new Label();
        String[] iconPath = {folder.getIconPath()};

        chooseIcon.setMaxWidth(Double.MAX_VALUE);
        save.setMaxWidth(Double.MAX_VALUE);
        chooseIcon.setOnAction(event -> IconPickerDialog.open(path -> iconPath[0] = path));
        save.setOnAction(event -> {
            String name = nameField.getText();
            if (name == null || name.isBlank()) {
                error.setText("Der Ordnername darf nicht leer sein.");
                return;
            }
            folder.setName(name);
            folder.setIconPath(iconPath[0]);
            MenuPersistence.save(MenuManager.getRootMenu());
            StreamDeckApplication.refreshUI();
            stage.close();
        });

        VBox layout = new VBox(12, new Label("Ordnername:"), nameField,
                chooseIcon, error, save);
        layout.setPadding(new Insets(20));
        Scene scene = new Scene(layout, 300, 210);
        Theme.apply(scene);
        stage.setScene(scene);
        stage.show();
    }
}

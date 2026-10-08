package com.example.streamdeck;

import com.example.streamdeck.action.ui.component.StreamButton;
import com.example.streamdeck.model.DeckItem;
import com.example.streamdeck.model.DeckState;
import com.example.streamdeck.model.Folder;
import com.example.streamdeck.model.Menu;
import com.example.streamdeck.service.AudioManager;
import com.example.streamdeck.service.MenuManager;
import com.example.streamdeck.service.MenuPersistence;
import com.example.streamdeck.service.PicoSerialService;
import com.example.streamdeck.service.ObsManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.layout.*;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputDialog;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.util.Duration;


public class HelloApplication extends Application {

    private Rectangle sliderBackground;
    private Rectangle sliderFill;
    StreamButton[] buttons = new StreamButton[12];
    private double smoothedSlider = 0;
    private static HelloApplication instance;
    private static Stage mainStage;
    private javafx.scene.control.Label statusLabel;
    private javafx.scene.control.Label feedbackLabel;
    private javafx.scene.control.Label picoStatusLabel;
    private PicoSerialService picoSerialService;
    private ComboBox<String> profileSelector;
    private ComboBox<String> pageSelector;
    private boolean refreshingDeckSelectors;


    @Override
    public void start(Stage stage) {
        instance = this;
        mainStage = stage;
        // ===== DARK BACKGROUND =====
        BorderPane mainRoot = new BorderPane();
        statusLabel = new javafx.scene.control.Label("Lautstärke-Ziel: keine App ausgewählt");
        statusLabel.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        feedbackLabel = new Label("Bereit");
        feedbackLabel.setStyle("-fx-text-fill: #b0b0b0; -fx-font-size: 12px;");
        AudioManager.setStatusListener(message -> Platform.runLater(() -> updateStatus(message)));
        ObsManager.getInstance().setStatusListener(
                message -> Platform.runLater(() -> updateStatus(message)));
        picoStatusLabel = new javafx.scene.control.Label("Pico: Verbindung wird aufgebaut …");
        picoStatusLabel.setStyle("-fx-text-fill: #ffd166; -fx-font-size: 12px;");

        HBox topBar = new HBox(16, statusLabel, feedbackLabel, picoStatusLabel);
        topBar.setAlignment(Pos.CENTER);
        topBar.setStyle("-fx-background-color: #1a1a1a;");
        topBar.setPrefHeight(40);

        profileSelector = new ComboBox<>();
        pageSelector = new ComboBox<>();
        Button addProfileButton = new Button("+ Profil");
        Button addPageButton = new Button("+ Seite");
        HBox deckToolbar = new HBox(8,
                new Label("Profil"), profileSelector,
                addProfileButton,
                new Label("Seite"), pageSelector,
                addPageButton);
        deckToolbar.setAlignment(Pos.CENTER);
        deckToolbar.setStyle("-fx-background-color: #181818;");
        mainRoot.setTop(new VBox(topBar, deckToolbar));

        profileSelector.setOnAction(event -> {
            if (!refreshingDeckSelectors && profileSelector.getSelectionModel().getSelectedIndex() >= 0) {
                MenuManager.setActiveProfile(profileSelector.getSelectionModel().getSelectedIndex());
            }
        });
        pageSelector.setOnAction(event -> {
            if (!refreshingDeckSelectors && pageSelector.getSelectionModel().getSelectedIndex() >= 0) {
                MenuManager.setActivePage(pageSelector.getSelectionModel().getSelectedIndex());
            }
        });
        addProfileButton.setOnAction(event -> promptForProfile());
        addPageButton.setOnAction(event -> promptForPage());

        mainRoot.setStyle("-fx-background-color: #121212;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);

        int index = 0;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {

                StreamButton button = new StreamButton(index + 1);
                buttons[index] = button;

                grid.add(button.getView(), col, row);
                index++;
            }
        }

        mainRoot.setCenter(grid);


        // ===== CUSTOM VERTICAL SLIDER =====

        sliderBackground = new Rectangle(30, 250);
        sliderBackground.setArcWidth(20);
        sliderBackground.setArcHeight(20);
        sliderBackground.setFill(Color.web("#1a1a1a"));

        sliderFill = new Rectangle(30, 0);
        sliderFill.setArcWidth(20);
        sliderFill.setArcHeight(20);
        sliderFill.setFill(Color.web("#00ffaa"));

        // Stack damit fill von unten wächst
        StackPane sliderPane = new StackPane(sliderBackground, sliderFill);
        sliderPane.setAlignment(Pos.BOTTOM_CENTER);

        VBox sliderBox = new VBox(sliderPane);
        sliderBox.setAlignment(Pos.CENTER);
        sliderBox.setPrefWidth(100);

        mainRoot.setRight(sliderBox);


        Scene scene = new Scene(mainRoot, 550, 400);
        scene.getStylesheets().add(
                getClass().getResource("/style.css").toExternalForm()
        );
        stage.setTitle("StreamDeck");
        stage.setScene(scene);
        stage.setAlwaysOnTop(true);
        stage.setOnCloseRequest(event -> stopSerial());
        stage.show();

        DeckState deckState;
        if (MenuPersistence.exists()) {
            deckState = MenuPersistence.loadState();
        } else {
            Menu root = new Menu();
            root.setItem(0, new Folder("Volume"));
            root.setItem(1, new Folder("Sounds"));
            deckState = DeckState.createDefault(root);
        }

        MenuManager.setDeckState(deckState);
        MenuPersistence.saveState(deckState);
        refreshUI();
        refreshDeckSelectors();


        startSerial();
    }
    public static Stage getMainStage() {
        return mainStage;
    }

    public static void refreshDeckSelectors() {
        if (instance == null || instance.profileSelector == null || instance.pageSelector == null) return;

        instance.refreshingDeckSelectors = true;
        instance.profileSelector.getItems().setAll(MenuManager.getProfiles().stream()
                .map(profile -> profile.getName()).toList());
        instance.profileSelector.getSelectionModel().select(
                MenuManager.getDeckState().getActiveProfileIndex());
        instance.pageSelector.getItems().setAll(MenuManager.getActiveProfile().getPages().stream()
                .map(page -> page.getName()).toList());
        instance.pageSelector.getSelectionModel().select(
                MenuManager.getDeckState().getActivePageIndex());
        instance.refreshingDeckSelectors = false;
    }

    private void promptForProfile() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(mainStage);
        dialog.setTitle("Profil erstellen");
        dialog.setHeaderText("Neues Profil");
        dialog.setContentText("Name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!MenuManager.addProfile(name)) {
                updateStatus("Profilname ist leer oder bereits vergeben.");
            }
        });
    }

    private void promptForPage() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(mainStage);
        dialog.setTitle("Seite erstellen");
        dialog.setHeaderText("Neue Seite im aktiven Profil");
        dialog.setContentText("Name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!MenuManager.addPage(name)) {
                updateStatus("Seitenname ist leer oder im Profil bereits vergeben.");
            }
        });
    }

    private void startSerial() {
        String configuredPort = System.getProperty("streamdeck.serial.port", "COM3");
        picoSerialService = new PicoSerialService(
                configuredPort,
                value -> Platform.runLater(() -> handleSliderValue(value)),
                (id, down) -> Platform.runLater(() -> handleHardwareButton(id, down)),
                status -> Platform.runLater(() -> updatePicoStatus(status))
        );
        picoSerialService.start();
    }

    private void handleSliderValue(int percent) {
        int stepped = (percent / 2) * 2;
        if (stepped == (int) smoothedSlider) return;
        smoothedSlider = stepped;
        double normalized = smoothedSlider / 100.0;
        animateSlider(normalized);
        AudioManager.setVolume(normalized);
    }

    private void handleHardwareButton(int id, boolean down) {
        StreamButton button = buttons[id - 1];
        if (down) {
            button.press();
            button.trigger();
        } else {
            button.release();
        }
    }

    private void updatePicoStatus(String status) {
        picoStatusLabel.setText(status);
        picoStatusLabel.setStyle(status.startsWith("Pico verbunden")
                ? "-fx-text-fill: #00ffaa; -fx-font-size: 12px;"
                : "-fx-text-fill: #ffd166; -fx-font-size: 12px;");
    }

    private void stopSerial() {
        if (picoSerialService != null) {
            picoSerialService.close();
            picoSerialService = null;
        }
    }

    @Override
    public void stop() {
        stopSerial();
    }
    private void updateButtons() {

        Menu current = MenuManager.getCurrentMenu();

        for (int i = 0; i < 12; i++) {

            DeckItem item = current.getItem(i);

            if (item != null) {
                buttons[i].update(item);

            } else {
                buttons[i].setLabel("");
            }
        }
    }

    public static void refreshUI() {

        if (instance == null) return;

        Menu current = MenuManager.getCurrentMenu();

        for (int i = 0; i < 12; i++) {

            DeckItem item = current.getItem(i);

            instance.buttons[i].update(item);
        }
    }

    private void animateSlider(double percent) {

        double maxHeight = 250; // gleiche Höhe wie Background
        double targetHeight = percent * maxHeight;

        Timeline timeline = new Timeline(
                new KeyFrame(
                        Duration.millis(120),
                        new KeyValue(sliderFill.heightProperty(), targetHeight)
                )
        );

        timeline.play();
    }

    public static void updateStatus(String text) {
        if (instance != null) {
            instance.feedbackLabel.setText(text);
        }
    }

    public static void updateTargetStatus(String processName) {
        if (instance != null) {
            instance.statusLabel.setText("Lautstärke-Ziel: " + processName);
        }
    }


    private void handleButtonPress(int id) {

        if (id >= 1 && id <= 12) {
            buttons[id - 1].activate();
        }
    }

    public static void main(String[] args) {
        launch();
    }
}

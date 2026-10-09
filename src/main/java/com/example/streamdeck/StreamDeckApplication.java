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
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.layout.*;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.util.Duration;


public class StreamDeckApplication extends Application {

    private Rectangle sliderBackground;
    private Rectangle sliderFill;
    StreamButton[] buttons = new StreamButton[12];
    private double smoothedSlider = 0;
    private static StreamDeckApplication instance;
    private static Stage mainStage;
    private javafx.scene.control.Label statusLabel;
    private javafx.scene.control.Label feedbackLabel;
    private javafx.scene.control.Label picoStatusLabel;
    private Circle picoStatusIndicator;
    private PicoSerialService picoSerialService;
    private ComboBox<String> profileSelector;
    private ComboBox<String> pageSelector;
    private Button previousPageButton;
    private Button nextPageButton;
    private Label pageIndicatorLabel;
    private boolean refreshingDeckSelectors;


    @Override
    public void start(Stage stage) {
        instance = this;
        mainStage = stage;
        // ===== DARK BACKGROUND =====
        BorderPane mainRoot = new BorderPane();
        statusLabel = new javafx.scene.control.Label("Lautstärke-Ziel: keine App ausgewählt");
        statusLabel.getStyleClass().add("target-status");
        feedbackLabel = new Label("Bereit");
        feedbackLabel.getStyleClass().add("feedback-status");
        AudioManager.setStatusListener(message -> Platform.runLater(() -> updateStatus(message)));
        ObsManager.getInstance().setStatusListener(
                message -> Platform.runLater(() -> updateStatus(message)));
        picoStatusLabel = new Label("Pico");
        picoStatusLabel.getStyleClass().add("pico-status-label");
        picoStatusIndicator = new Circle(4, Color.web("#ffd166"));
        HBox picoStatus = new HBox(6, picoStatusIndicator, picoStatusLabel);
        picoStatus.setAlignment(Pos.CENTER);
        picoStatus.getStyleClass().add("pico-status");

        HBox topBar = new HBox(16, statusLabel, feedbackLabel, picoStatus);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("status-bar");
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        HBox.setHgrow(feedbackLabel, Priority.ALWAYS);

        profileSelector = new ComboBox<>();
        pageSelector = new ComboBox<>();
        previousPageButton = new Button("‹");
        nextPageButton = new Button("›");
        pageIndicatorLabel = new Label();
        previousPageButton.getStyleClass().add("page-navigation-button");
        nextPageButton.getStyleClass().add("page-navigation-button");
        previousPageButton.setTooltip(new javafx.scene.control.Tooltip("Zur vorherigen Seite wechseln"));
        nextPageButton.setTooltip(new javafx.scene.control.Tooltip("Zur nächsten Seite wechseln"));
        previousPageButton.setOnAction(event -> {
            int pageCount = MenuManager.getActiveProfile().getPages().size();
            if (pageCount > 1) {
                int previousPage = (MenuManager.getDeckState().getActivePageIndex() - 1 + pageCount) % pageCount;
                MenuManager.setActivePage(previousPage);
            }
        });
        nextPageButton.setOnAction(event -> {
            int pageCount = MenuManager.getActiveProfile().getPages().size();
            if (pageCount > 1) {
                int nextPage = (MenuManager.getDeckState().getActivePageIndex() + 1) % pageCount;
                MenuManager.setActivePage(nextPage);
            }
        });
        Button addProfileButton = new Button("+ Profil");
        Button renameProfileButton = new Button("Profil umbenennen");
        Button deleteProfileButton = new Button("Profil löschen");
        Button addPageButton = new Button("+ Seite");
        Button renamePageButton = new Button("Seite umbenennen");
        Button deletePageButton = new Button("Seite löschen");
        HBox profileToolbar = new HBox(8,
                new Label("Profil"), profileSelector,
                addProfileButton,
                renameProfileButton,
                deleteProfileButton);
        HBox pageToolbar = new HBox(8,
                new Label("Seite"), pageSelector,
                addPageButton,
                renamePageButton,
                deletePageButton);
        VBox deckToolbar = new VBox(4, profileToolbar, pageToolbar);
        profileToolbar.setAlignment(Pos.CENTER);
        pageToolbar.setAlignment(Pos.CENTER);
        profileToolbar.getStyleClass().addAll("deck-toolbar-row", "profile-toolbar");
        pageToolbar.getStyleClass().addAll("deck-toolbar-row", "page-toolbar");
        profileSelector.getStyleClass().add("deck-selector");
        pageSelector.getStyleClass().add("deck-selector");
        addProfileButton.getStyleClass().add("toolbar-primary");
        addPageButton.getStyleClass().add("toolbar-primary");
        renameProfileButton.getStyleClass().add("toolbar-secondary");
        deleteProfileButton.getStyleClass().add("toolbar-secondary");
        renamePageButton.getStyleClass().add("toolbar-secondary");
        deletePageButton.getStyleClass().add("toolbar-secondary");
        deckToolbar.getStyleClass().add("deck-toolbar");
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
        renameProfileButton.setOnAction(event -> promptToRenameProfile());
        deleteProfileButton.setOnAction(event -> confirmDeleteProfile());
        addPageButton.setOnAction(event -> promptForPage());
        renamePageButton.setOnAction(event -> promptToRenamePage());
        deletePageButton.setOnAction(event -> confirmDeletePage());

        mainRoot.getStyleClass().add("app-shell");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setAlignment(Pos.CENTER);
        grid.getStyleClass().add("deck-grid");

        int index = 0;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {

                StreamButton button = new StreamButton(index + 1);
                buttons[index] = button;

                grid.add(button.getView(), col, row);
                index++;
            }
        }

        HBox pageNavigation = new HBox(8, previousPageButton, pageIndicatorLabel, nextPageButton);
        pageNavigation.setAlignment(Pos.CENTER_RIGHT);
        previousPageButton.setPrefSize(32, 30);
        nextPageButton.setPrefSize(32, 30);
        VBox deckArea = new VBox(12, grid, pageNavigation);
        deckArea.setAlignment(Pos.CENTER);
        deckArea.setPadding(new Insets(14, 18, 14, 26));
        mainRoot.setCenter(deckArea);


        // ===== CUSTOM VERTICAL SLIDER =====

        sliderBackground = new Rectangle(14, 260);
        sliderBackground.setArcWidth(14);
        sliderBackground.setArcHeight(14);
        sliderBackground.setFill(Color.web("#292b2f"));

        sliderFill = new Rectangle(14, 0);
        sliderFill.setArcWidth(14);
        sliderFill.setArcHeight(14);
        sliderFill.setFill(Color.web("#00a8e0"));

        // Stack damit fill von unten wächst
        StackPane sliderPane = new StackPane(sliderBackground, sliderFill);
        sliderPane.setAlignment(Pos.BOTTOM_CENTER);

        VBox sliderBox = new VBox(sliderPane);
        sliderBox.setAlignment(Pos.CENTER);
        sliderBox.setPrefWidth(46);
        sliderBox.getStyleClass().add("slider-rail");
        BorderPane.setMargin(sliderBox, new Insets(24, 24, 24, 0));

        mainRoot.setRight(sliderBox);


        Scene scene = new Scene(mainRoot, 780, 610);
        scene.getStylesheets().add(
                getClass().getResource("/style.css").toExternalForm()
        );
        stage.setTitle("StreamDeck");
        stage.setScene(scene);
        stage.setMinWidth(700);
        stage.setMinHeight(560);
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
        int pageCount = MenuManager.getActiveProfile().getPages().size();
        int activePage = MenuManager.getDeckState().getActivePageIndex();
        instance.pageIndicatorLabel.setText("Seite " + (activePage + 1) + " / " + pageCount);
        instance.previousPageButton.setDisable(pageCount <= 1);
        instance.nextPageButton.setDisable(pageCount <= 1);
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

    private void promptToRenameProfile() {
        TextInputDialog dialog = new TextInputDialog(MenuManager.getActiveProfile().getName());
        dialog.initOwner(mainStage);
        dialog.setTitle("Profil umbenennen");
        dialog.setHeaderText("Aktives Profil umbenennen");
        dialog.setContentText("Neuer Name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!MenuManager.renameActiveProfile(name)) {
                updateStatus("Profilname ist leer oder bereits vergeben.");
            }
        });
    }

    private void confirmDeleteProfile() {
        String profileName = MenuManager.getActiveProfile().getName();
        if (MenuManager.getProfiles().size() <= 1) {
            updateStatus("Das letzte Profil kann nicht gelöscht werden.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Profil „" + profileName + "“ und alle darin enthaltenen Seiten löschen?",
                ButtonType.CANCEL, ButtonType.OK);
        confirmation.initOwner(mainStage);
        confirmation.setTitle("Profil löschen");
        confirmation.setHeaderText("Aktives Profil löschen");
        confirmation.showAndWait().filter(ButtonType.OK::equals).ifPresent(button ->
                MenuManager.deleteActiveProfile());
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

    private void promptToRenamePage() {
        TextInputDialog dialog = new TextInputDialog(MenuManager.getActivePage().getName());
        dialog.initOwner(mainStage);
        dialog.setTitle("Seite umbenennen");
        dialog.setHeaderText("Aktive Seite umbenennen");
        dialog.setContentText("Neuer Name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!MenuManager.renameActivePage(name)) {
                updateStatus("Seitenname ist leer oder im Profil bereits vergeben.");
            }
        });
    }

    private void confirmDeletePage() {
        String pageName = MenuManager.getActivePage().getName();
        if (MenuManager.getActiveProfile().getPages().size() <= 1) {
            updateStatus("Die letzte Seite eines Profils kann nicht gelöscht werden.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Seite \u201e" + pageName + "\u201c und alle darin enthaltenen Buttons löschen?",
                ButtonType.CANCEL, ButtonType.OK);
        confirmation.initOwner(mainStage);
        confirmation.setTitle("Seite löschen");
        confirmation.setHeaderText("Aktive Seite löschen");
        confirmation.showAndWait().filter(ButtonType.OK::equals).ifPresent(button ->
                MenuManager.deleteActivePage());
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
        boolean connected = status.startsWith("Pico verbunden");
        picoStatusIndicator.setFill(Color.web(connected ? "#00ffaa" : "#ffd166"));
        picoStatusLabel.setTooltip(new javafx.scene.control.Tooltip(
                connected ? "Pico verbunden" : "Pico nicht verbunden"));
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

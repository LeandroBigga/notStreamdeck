package com.example.streamdeck.action.ui.component;

import com.example.streamdeck.action.ui.BackAction;
import com.example.streamdeck.model.DeckItem;
import com.example.streamdeck.model.Folder;
import com.example.streamdeck.service.MenuManager;
import com.example.streamdeck.ui.dialog.ConfigDialog;
import javafx.animation.PauseTransition;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.text.Font;
import javafx.util.Duration;
public class StreamButton {

    private final int id;

    private final StackPane view;
    private final Rectangle background;
    private final Text label;
    private ImageView iconView = new ImageView();

    private final DropShadow glow;

    private DeckItem action;

    public StreamButton(int id) {
        this.id = id;

        // Hintergrund
        background = new Rectangle(106, 106);
        background.setArcWidth(14);
        background.setArcHeight(14);
        background.getStyleClass().add("deck-key-surface");

        iconView.setFitWidth(68);
        iconView.setFitHeight(68);

        // Text
        label = new Text("");
        label.setFill(Color.WHITE);
        label.setFont(Font.font("Segoe UI", 12));

        // StackPane enthält beides
        view = new StackPane(background, iconView, label);
        view.getStyleClass().add("deck-key");
        view.setPrefSize(110, 110);


        // Glow Effekt
        glow = new DropShadow();
        glow.setColor(Color.web("#00a8e0"));
        glow.setRadius(18);
        glow.setSpread(0.12);

        enableDragAndDrop();

        // UI Klick → Konfiguration öffnen
        view.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                if (action != null) {
                    action.execute();
                } else {
                    ConfigDialog.open(this);
                }
            } else if (e.getButton() == javafx.scene.input.MouseButton.SECONDARY) {
                ConfigDialog.open(this);
            }
        });

    }
    private void enableDragAndDrop() {

        view.setOnDragDetected(event -> {

            DeckItem item = MenuManager.getCurrentMenu().getItem(id - 1);

            if (item == null || item instanceof BackAction) {
                event.consume();
                return;
            }

            Dragboard dragboard = view.startDragAndDrop(TransferMode.MOVE);

            ClipboardContent content = new ClipboardContent();
            content.putString(String.valueOf(id));
            dragboard.setContent(content);

            view.setOpacity(0.5);

            event.consume();
        });

        view.setOnDragOver(event -> {

            Dragboard dragboard = event.getDragboard();

            if (event.getGestureSource() != view && dragboard.hasString()) {

                DeckItem targetItem = MenuManager.getCurrentMenu().getItem(id - 1);

                if (!(targetItem instanceof BackAction)) {
                    event.acceptTransferModes(TransferMode.MOVE);
                    setDropTargetMarker(true);
                }
            }

            event.consume();
        });

        view.setOnDragExited(event -> {
            setDropTargetMarker(false);
            restoreOutline();
            event.consume();
        });

        view.setOnDragDropped(event -> {

            Dragboard dragboard = event.getDragboard();
            boolean success = false;

            if (dragboard.hasString()) {
                try {
                    int sourceButtonId = Integer.parseInt(dragboard.getString());
                    int targetButtonId = id;

                    success = MenuManager.moveOrSwapItem(
                            sourceButtonId - 1,
                            targetButtonId - 1
                    );

                } catch (NumberFormatException ignored) {
                    success = false;
                }
            }

            setDropTargetMarker(false);
            restoreOutline();
            event.setDropCompleted(success);
            event.consume();
        });

        view.setOnDragDone(event -> {
            view.setOpacity(1.0);
            setDropTargetMarker(false);
            restoreOutline();
            event.consume();
        });
    }
    public StackPane getView() {
        return view;
    }

    public int getId() {
        return id;
    }

    public void setLabel(String text) {
        label.setText(text);
    }

    public void update(DeckItem item) {
        action = item;
        restoreOutline();

        if (item == null) {
            label.setText("+");
            iconView.setImage(null);
            return;
        }

        String icon = item.getIconPath();

        if (icon != null && !icon.isEmpty()) {

            Image img = new Image("file:" + icon);
            iconView.setImage(img);
            label.setText("");

        } else {

            iconView.setImage(null);
            label.setText(item.getLabel());
        }

    }

    private void restoreOutline() {
        boolean folder = action instanceof Folder;
        view.getStyleClass().remove("folder-key");
        if (folder) view.getStyleClass().add("folder-key");
    }

    private void setDropTargetMarker(boolean active) {
        if (active) {
            if (!view.getStyleClass().contains("drop-target")) {
                view.getStyleClass().add("drop-target");
            }
            return;
        }
        while (view.getStyleClass().remove("drop-target")) {
            // Clear any duplicate markers left by repeated drag-over events.
        }
    }


    public void setAction(DeckItem action) {
        this.action = action;
    }
    public void setIcon(Image img) {
        iconView.setImage(img);
    }
    public void trigger() {
        if (action != null) {
            action.execute();
        }
    }

    public void press() {
        background.setEffect(glow);
        background.setFill(Color.web("#34383d"));
    }

    public void release() {
        background.setEffect(null);
        background.setFill(Color.web("#25282c"));
    }

    public void activate() {

        background.setEffect(glow);
        background.setFill(Color.web("#2a2a2a"));

        PauseTransition pause = new PauseTransition(Duration.millis(300));

        pause.setOnFinished(e -> {
            background.setEffect(null);
            background.setFill(Color.web("#25282c"));
        });

        pause.play();
    }
}

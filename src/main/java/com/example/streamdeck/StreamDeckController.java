package com.example.streamdeck;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class StreamDeckController {
    @FXML
    private Label statusText;

    @FXML
    protected void onReadyButtonClick() {
        statusText.setText("Stream Deck ist bereit.");
    }
}

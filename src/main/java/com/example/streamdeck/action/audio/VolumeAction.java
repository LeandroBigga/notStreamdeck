package com.example.streamdeck.action.audio;

import com.example.streamdeck.model.DeckItem;

public class VolumeAction implements DeckItem {

    private final int volumeChange;

    public VolumeAction(int volumeChange) {
        this.volumeChange = volumeChange;
    }

    @Override
    public void execute() {
        System.out.println("Volume change: " + volumeChange);
        // später echte Lautstärke ändern
    }

    @Override
    public String getDescription() {
        return "Volume " + (volumeChange > 0 ? "+" : "") + volumeChange;
    }

    @Override
    public String getLabel() {
        return getDescription();
    }

    public int getVolumeChange() {
        return volumeChange;
    }
}

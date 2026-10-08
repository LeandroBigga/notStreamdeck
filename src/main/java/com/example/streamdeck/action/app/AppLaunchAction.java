package com.example.streamdeck.action.app;

import com.example.streamdeck.model.DeckItem;

import java.io.IOException;
import java.io.File;

public class AppLaunchAction implements DeckItem {

    private final String path;

    public AppLaunchAction(String path) {
        this.path = path;
    }

    @Override
    public void execute() {
        try {
            Runtime.getRuntime().exec(path);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String getDescription() {
        return "Launch: " + path;
    }

    @Override
    public String getLabel() {
        return path == null || path.isBlank() ? "Launch App" : new File(path).getName();
    }

    public String getPath() {
        return path;
    }
}

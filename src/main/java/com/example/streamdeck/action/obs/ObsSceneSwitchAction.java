package com.example.streamdeck.action.obs;

import com.example.streamdeck.model.DeckItem;
import com.example.streamdeck.service.ObsManager;

public class ObsSceneSwitchAction implements DeckItem {

    private final String sceneName;
    private final String iconPath;

    public ObsSceneSwitchAction(String sceneName) {
        this(sceneName, null);
    }

    public ObsSceneSwitchAction(String sceneName, String iconPath) {
        this.sceneName = sceneName;
        this.iconPath = iconPath;
    }

    public String getSceneName() {
        return sceneName;
    }

    @Override
    public void execute() {
        ObsManager.getInstance().switchScene(sceneName);
    }

    @Override
    public String getLabel() {
        return "OBS: " + sceneName;
    }

    @Override
    public String getIconPath() {
        return iconPath;
    }

    @Override
    public String getDescription() {
        return "OBS Szene: " + sceneName;
    }
}

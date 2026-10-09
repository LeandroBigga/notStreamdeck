package com.example.streamdeck.service;

import com.example.streamdeck.action.app.OpenAppAction;
import com.example.streamdeck.action.app.AppLaunchAction;
import com.example.streamdeck.action.audio.SelectAppVolumeAction;
import com.example.streamdeck.action.audio.SoundAction;
import com.example.streamdeck.action.audio.VolumeAction;
import com.example.streamdeck.action.obs.ObsSceneSwitchAction;
import com.example.streamdeck.action.spotify.SpotifyControlAction;
import com.example.streamdeck.model.*;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class MenuPersistence {

    private static final String FILE = "menu.json";
    private static final String FILE_PROPERTY = "streamdeck.menu.file";
    private static final Gson gson = new Gson();

    // ===== SAVE =====
    public static void save(Menu rootMenu) {
        DeckState state = MenuManager.getDeckState();
        if (state == null) state = DeckState.createDefault(rootMenu);
        if (rootMenu != null) state.getActivePage().setMenu(rootMenu);
        saveState(state);
    }

    public static void saveState(DeckState state) {
        if (state == null) return;
        state.normalize();

        Path filePath = filePath();
        Path temporaryPath = filePath.resolveSibling(filePath.getFileName() + ".tmp");
        try {
            Path parent = filePath.getParent();
            if (parent != null) Files.createDirectories(parent);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        try (Writer writer = Files.newBufferedWriter(temporaryPath)) {
            SerializableDeckState serializable = convertDeckState(state);
            gson.toJson(serializable, writer);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        try {
            try {
                Files.move(temporaryPath, filePath,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryPath, filePath,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ===== LOAD =====
    public static Menu load() {
        return loadState().getActivePage().getMenu();
    }

    public static DeckState loadState() {
        try (Reader reader = Files.newBufferedReader(filePath())) {
            JsonElement root = JsonParser.parseReader(reader);
            if (root != null && root.isJsonObject()
                    && root.getAsJsonObject().has("profiles")) {
                SerializableDeckState data = gson.fromJson(root, SerializableDeckState.class);
                return convertToDeckState(data);
            }
            SerializableMenu legacyMenu = gson.fromJson(root, SerializableMenu.class);
            return DeckState.createDefault(convertToMenu(legacyMenu));
        } catch (Exception e) {
            return DeckState.createDefault(new Menu());
        }
    }

    private static SerializableDeckState convertDeckState(DeckState state) {
        SerializableDeckState serializable = new SerializableDeckState();
        serializable.activeProfileIndex = state.getActiveProfileIndex();
        serializable.activePageIndex = state.getActivePageIndex();
        serializable.profiles = new SerializableProfile[state.getProfiles().size()];

        for (int profileIndex = 0; profileIndex < state.getProfiles().size(); profileIndex++) {
            DeckProfile profile = state.getProfiles().get(profileIndex);
            SerializableProfile serializableProfile = new SerializableProfile();
            serializableProfile.name = profile.getName();
            serializableProfile.pages = new SerializablePage[profile.getPages().size()];
            for (int pageIndex = 0; pageIndex < profile.getPages().size(); pageIndex++) {
                DeckPage page = profile.getPages().get(pageIndex);
                SerializablePage serializablePage = new SerializablePage();
                serializablePage.name = page.getName();
                serializablePage.menu = convertMenu(page.getMenu());
                serializableProfile.pages[pageIndex] = serializablePage;
            }
            serializable.profiles[profileIndex] = serializableProfile;
        }
        return serializable;
    }

    private static DeckState convertToDeckState(SerializableDeckState serializable) {
        if (serializable == null || serializable.profiles == null) {
            return DeckState.createDefault(new Menu());
        }

        DeckState state = new DeckState();
        for (SerializableProfile serializableProfile : serializable.profiles) {
            if (serializableProfile == null) continue;
            DeckProfile profile = new DeckProfile(serializableProfile.name);
            if (serializableProfile.pages != null) {
                for (SerializablePage serializablePage : serializableProfile.pages) {
                    if (serializablePage == null) continue;
                    profile.addPage(new DeckPage(serializablePage.name,
                            convertToMenu(serializablePage.menu)));
                }
            }
            state.getProfiles().add(profile);
        }
        state.setActiveProfileIndex(serializable.activeProfileIndex);
        state.setActivePageIndex(serializable.activePageIndex);
        state.normalize();
        return state;
    }

    // ==============================
    // ===== CONVERTER METHODS =====
    // ==============================

    private static SerializableMenu convertMenu(Menu menu) {

        SerializableMenu sm = new SerializableMenu();

        for (int i = 0; i < 12; i++) {

            DeckItem item = menu.getItem(i);
            if (item == null) continue;

            SerializableItem si = new SerializableItem();

            if (item instanceof Folder folder) {
                si.type = "folder";
                si.label = folder.getLabel();
                si.iconPath = folder.getIconPath();
                si.submenu = convertMenu(folder.getSubmenu());
            }

            else if (item instanceof SoundAction sound) {
                si.type = "sound";
                si.filePath = sound.getFilePath();
                si.iconPath = sound.getIconPathRaw();
            }


            else if (item instanceof SelectAppVolumeAction volume) {
                si.type = "volume";
                si.processName = volume.getProcessName();
                si.iconPath = volume.getIconPathRaw();
            }
            else if (item instanceof OpenAppAction app) {
                si.type = "openapp";
                si.exePath = app.getExePath();
                si.iconPath = app.getIconPathRaw();
            }

            else if (item instanceof SpotifyControlAction spotify) {
                si.type = "spotify";
                si.spotifyCommand = spotify.getCommand().name();
                si.iconPath = spotify.getIconPath();
            }
            else if (item instanceof ObsSceneSwitchAction obs) {
                si.type = "obs";
                si.sceneName = obs.getSceneName();
                si.iconPath = obs.getIconPath();
            }
            else if (item instanceof AppLaunchAction app) {
                si.type = "launch";
                si.exePath = app.getPath();
            }
            else if (item instanceof VolumeAction volume) {
                si.type = "volumeChange";
                si.volumeChange = volume.getVolumeChange();
            }

            sm.items[i] = si;
        }

        return sm;
    }


    private static Menu convertToMenu(SerializableMenu sm) {

        Menu menu = new Menu();
        if (sm == null) return menu;

        if (sm.items == null) return menu;

        for (int i = 0; i < Math.min(12, sm.items.length); i++) {

            SerializableItem si = sm.items[i];
            if (si == null) continue;

            if ("folder".equals(si.type)) {

                Folder folder = new Folder(si.label, si.iconPath);
                Menu sub = convertToMenu(si.submenu);

                for (int j = 0; j < 12; j++) {
                    folder.getSubmenu().setItem(j, sub.getItem(j));
                }

                menu.setItem(i, folder);
            }

            else if ("sound".equals(si.type)) {

                SoundAction sound =
                        new SoundAction(si.filePath, si.iconPath);

                menu.setItem(i, sound);
            }


            else if ("volume".equals(si.type)) {

                SelectAppVolumeAction volume =
                        new SelectAppVolumeAction(si.processName, si.iconPath);

                menu.setItem(i, volume);
            }
            else if ("openapp".equals(si.type)) {  // ✅ neu
                OpenAppAction app = new OpenAppAction(si.exePath, si.iconPath);
                menu.setItem(i, app);
            }

            else if ("spotify".equals(si.type)) {
                try {
                    SpotifyControlAction.Command cmd =
                            SpotifyControlAction.Command.valueOf(si.spotifyCommand);
                    menu.setItem(i, new SpotifyControlAction(cmd, si.iconPath));
                } catch (IllegalArgumentException | NullPointerException ignored) {
                    // Ignore invalid action data and keep loading the remaining menu.
                }
            }
            else if ("obs".equals(si.type)) {
                if (si.sceneName != null && !si.sceneName.isBlank()) {
                    menu.setItem(i, new ObsSceneSwitchAction(si.sceneName, si.iconPath));
                }
            }
            else if ("launch".equals(si.type)) {
                menu.setItem(i, new AppLaunchAction(si.exePath));
            }
            else if ("volumeChange".equals(si.type)) {
                menu.setItem(i, new VolumeAction(si.volumeChange));
            }


        }

        return menu;
    }

    public static boolean exists() {
        return Files.isRegularFile(filePath());
    }

    private static Path filePath() {
        return Path.of(System.getProperty(FILE_PROPERTY, FILE));
    }

}

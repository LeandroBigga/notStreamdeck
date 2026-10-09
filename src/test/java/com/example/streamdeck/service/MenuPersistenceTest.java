package com.example.streamdeck.service;

import com.example.streamdeck.action.app.OpenAppAction;
import com.example.streamdeck.action.audio.SelectAppVolumeAction;
import com.example.streamdeck.action.obs.ObsSceneSwitchAction;
import com.example.streamdeck.action.spotify.SpotifyControlAction;
import com.example.streamdeck.model.DeckPage;
import com.example.streamdeck.model.DeckProfile;
import com.example.streamdeck.model.DeckState;
import com.example.streamdeck.model.Folder;
import com.example.streamdeck.model.Menu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuPersistenceTest {

    private static final String MENU_FILE_PROPERTY = "streamdeck.menu.file";

    @TempDir
    Path temporaryDirectory;

    private String previousMenuFile;

    @BeforeEach
    void isolateMenuFile() {
        previousMenuFile = System.getProperty(MENU_FILE_PROPERTY);
        System.setProperty(MENU_FILE_PROPERTY,
                temporaryDirectory.resolve("menu.json").toString());
    }

    @AfterEach
    void restoreMenuFile() {
        if (previousMenuFile == null) {
            System.clearProperty(MENU_FILE_PROPERTY);
        } else {
            System.setProperty(MENU_FILE_PROPERTY, previousMenuFile);
        }
    }

    @Test
    void savesProfilesPagesSelectionAndActions() {
        DeckState state = DeckState.createDefault(new Menu());
        DeckProfile work = state.getProfiles().getFirst();
        work.getPages().getFirst().getMenu().setItem(0,
                new OpenAppAction("C:\\Apps\\Editor.exe", "icons/editor.png"));

        work.getPages().getFirst().getMenu().setItem(1, new Folder("Tools", "icons/folder.png"));
        ((Folder) work.getPages().getFirst().getMenu().getItem(1))
                .getSubmenu().setItem(0, new Folder("Nested", "icons/nested.png"));
        ((Folder) ((Folder) work.getPages().getFirst().getMenu().getItem(1))
                .getSubmenu().getItem(0)).getSubmenu().setItem(3,
                new SelectAppVolumeAction("music.exe", "icons/volume.png"));

        DeckProfile gaming = new DeckProfile("Gaming");
        Menu firstPageMenu = new Menu();
        firstPageMenu.setItem(0, new SpotifyControlAction(
                SpotifyControlAction.Command.PLAY_PAUSE, "icons/spotify.png"));
        gaming.addPage(new DeckPage("Controls", firstPageMenu));
        Menu secondPageMenu = new Menu();
        secondPageMenu.setItem(0, new ObsSceneSwitchAction("Gameplay", "icons/obs.png"));
        secondPageMenu.setItem(1, new OpenAppAction("C:\\Games\\Game.exe", null));
        gaming.addPage(new DeckPage("Streaming", secondPageMenu));
        state.getProfiles().add(gaming);
        state.setActiveProfileIndex(1);
        state.setActivePageIndex(1);

        MenuPersistence.saveState(state);
        DeckState loaded = MenuPersistence.loadState();

        assertEquals(2, loaded.getProfiles().size());
        assertEquals("Gaming", loaded.getActiveProfile().getName());
        assertEquals(1, loaded.getActiveProfileIndex());
        assertEquals("Streaming", loaded.getActivePage().getName());
        assertEquals(1, loaded.getActivePageIndex());
        assertEquals("Gameplay", assertInstanceOf(ObsSceneSwitchAction.class,
                loaded.getActivePage().getMenu().getItem(0)).getSceneName());
        assertEquals("Game.exe", assertInstanceOf(OpenAppAction.class,
                loaded.getActivePage().getMenu().getItem(1)).getLabel());

        Menu loadedWorkMenu = loaded.getProfiles().getFirst().getPages().getFirst().getMenu();
        Folder loadedFolder = assertInstanceOf(Folder.class, loadedWorkMenu.getItem(1));
        assertEquals("icons/folder.png", loadedFolder.getIconPath());
        Folder nestedFolder = assertInstanceOf(Folder.class,
                loadedFolder.getSubmenu().getItem(0));
        SelectAppVolumeAction volume = assertInstanceOf(SelectAppVolumeAction.class,
                nestedFolder.getSubmenu().getItem(3));
        assertEquals("music.exe", volume.getProcessName());
        assertInstanceOf(SpotifyControlAction.class,
                loaded.getProfiles().get(1).getPages().get(0).getMenu().getItem(0));

        assertTrue(MenuPersistence.exists());
        assertFalse(Files.exists(temporaryDirectory.resolve("menu.json.tmp")));
    }

    @Test
    void migratesLegacySingleMenuToDefaultProfileAndPage() throws Exception {
        String legacyMenu = """
                {"items":[
                  {"type":"folder","label":"Legacy Tools","iconPath":"icons/folder.png",
                   "submenu":{"items":[{"type":"volume","processName":"music.exe"}]}},
                  {"type":"spotify","spotifyCommand":"NEXT","iconPath":"icons/spotify.png"}
                ]}
                """;
        Files.writeString(Path.of(System.getProperty(MENU_FILE_PROPERTY)), legacyMenu);

        DeckState migrated = MenuPersistence.loadState();

        assertEquals(1, migrated.getProfiles().size());
        assertEquals("Standard", migrated.getActiveProfile().getName());
        assertEquals(1, migrated.getActiveProfile().getPages().size());
        assertEquals("Seite 1", migrated.getActivePage().getName());
        Folder folder = assertInstanceOf(Folder.class,
                migrated.getActivePage().getMenu().getItem(0));
        assertEquals("icons/folder.png", folder.getIconPath());
        assertEquals("music.exe", assertInstanceOf(SelectAppVolumeAction.class,
                folder.getSubmenu().getItem(0)).getProcessName());
        assertEquals(SpotifyControlAction.Command.NEXT,
                assertInstanceOf(SpotifyControlAction.class,
                        migrated.getActivePage().getMenu().getItem(1)).getCommand());
    }

    @Test
    void missingMenuFileProducesOneEmptyDefaultPage() {
        DeckState loaded = MenuPersistence.loadState();

        assertEquals(1, loaded.getProfiles().size());
        assertEquals("Standard", loaded.getActiveProfile().getName());
        assertEquals(1, loaded.getActiveProfile().getPages().size());
        assertTrue(loaded.getActivePage().getMenu().getItem(0) == null);
        assertFalse(MenuPersistence.exists());
    }
}

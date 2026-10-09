package com.example.streamdeck.service;

import com.example.streamdeck.model.DeckPage;
import com.example.streamdeck.model.DeckProfile;
import com.example.streamdeck.model.DeckState;
import com.example.streamdeck.model.Menu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileManagementTest {

    private static final String MENU_FILE_PROPERTY = "streamdeck.menu.file";

    @TempDir
    Path temporaryDirectory;

    private String previousMenuFile;

    @BeforeEach
    void setUp() {
        previousMenuFile = System.getProperty(MENU_FILE_PROPERTY);
        System.setProperty(MENU_FILE_PROPERTY,
                temporaryDirectory.resolve("menu.json").toString());
        MenuManager.setDeckState(DeckState.createDefault(new Menu()));
    }

    @AfterEach
    void tearDown() {
        MenuManager.setDeckState(DeckState.createDefault(new Menu()));
        if (previousMenuFile == null) {
            System.clearProperty(MENU_FILE_PROPERTY);
        } else {
            System.setProperty(MENU_FILE_PROPERTY, previousMenuFile);
        }
    }

    @Test
    void renamesActiveProfileAndPersistsTheName() {
        assertTrue(MenuManager.renameActiveProfile("  Work  "));

        assertEquals("Work", MenuManager.getActiveProfile().getName());
        assertEquals("Work", MenuPersistence.loadState().getActiveProfile().getName());
    }

    @Test
    void rejectsBlankAndDuplicateProfileNamesCaseInsensitively() {
        DeckProfile gaming = new DeckProfile("Gaming");
        gaming.addPage(new DeckPage("Seite 1", new Menu()));
        MenuManager.getProfiles().add(gaming);

        assertFalse(MenuManager.renameActiveProfile("  "));
        assertFalse(MenuManager.renameActiveProfile("gAMING"));
        assertEquals("Standard", MenuManager.getActiveProfile().getName());
    }

    @Test
    void refusesToDeleteTheLastProfile() {
        assertFalse(MenuManager.deleteActiveProfile());

        assertEquals(1, MenuManager.getProfiles().size());
        assertEquals("Standard", MenuManager.getActiveProfile().getName());
    }

    @Test
    void deletingActiveProfileSelectsNextProfileAndPersistsSelection() {
        DeckProfile work = profile("Work");
        DeckProfile gaming = profile("Gaming");
        gaming.addPage(new DeckPage("Second page", new Menu()));
        MenuManager.getProfiles().add(work);
        MenuManager.getProfiles().add(gaming);
        MenuManager.getDeckState().setActiveProfileIndex(1);
        MenuManager.getDeckState().setActivePageIndex(1);

        assertTrue(MenuManager.deleteActiveProfile());

        assertEquals(2, MenuManager.getProfiles().size());
        assertEquals(1, MenuManager.getDeckState().getActiveProfileIndex());
        assertEquals("Gaming", MenuManager.getActiveProfile().getName());
        assertEquals(0, MenuManager.getDeckState().getActivePageIndex());

        DeckState savedState = MenuPersistence.loadState();
        assertEquals("Gaming", savedState.getActiveProfile().getName());
        assertEquals(1, savedState.getActiveProfileIndex());
    }

    private static DeckProfile profile(String name) {
        DeckProfile profile = new DeckProfile(name);
        profile.addPage(new DeckPage("Seite 1", new Menu()));
        return profile;
    }
}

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

class PageManagementTest {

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
    void renamesActivePageAndPersistsTheName() {
        assertTrue(MenuManager.renameActivePage("  Controls  "));

        assertEquals("Controls", MenuManager.getActivePage().getName());
        assertEquals("Controls", MenuPersistence.loadState().getActivePage().getName());
    }

    @Test
    void rejectsBlankAndDuplicatePageNamesWithinProfile() {
        MenuManager.getActiveProfile().addPage(page("Lighting"));

        assertFalse(MenuManager.renameActivePage("  "));
        assertFalse(MenuManager.renameActivePage("lIGHTING"));
        assertEquals("Seite 1", MenuManager.getActivePage().getName());
    }

    @Test
    void refusesToDeleteTheLastPage() {
        assertFalse(MenuManager.deleteActivePage());

        assertEquals(1, MenuManager.getActiveProfile().getPages().size());
        assertEquals("Seite 1", MenuManager.getActivePage().getName());
    }

    @Test
    void deletingActivePageSelectsARemainingPageAndPersistsSelection() {
        MenuManager.getActiveProfile().addPage(page("Middle"));
        MenuManager.getActiveProfile().addPage(page("Last"));
        MenuManager.getDeckState().setActivePageIndex(1);

        assertTrue(MenuManager.deleteActivePage());

        assertEquals(2, MenuManager.getActiveProfile().getPages().size());
        assertEquals(1, MenuManager.getDeckState().getActivePageIndex());
        assertEquals("Last", MenuManager.getActivePage().getName());

        DeckState savedState = MenuPersistence.loadState();
        assertEquals("Last", savedState.getActivePage().getName());
        assertEquals(1, savedState.getActivePageIndex());
    }

    @Test
    void deletingFinalPageSelectsPreviousPage() {
        MenuManager.getActiveProfile().addPage(page("Second"));
        MenuManager.getDeckState().setActivePageIndex(1);

        assertTrue(MenuManager.deleteActivePage());

        assertEquals(0, MenuManager.getDeckState().getActivePageIndex());
        assertEquals("Seite 1", MenuManager.getActivePage().getName());
    }

    private static DeckPage page(String name) {
        return new DeckPage(name, new Menu());
    }
}

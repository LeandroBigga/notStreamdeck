package com.example.streamdeck.service;

import com.example.streamdeck.action.ui.BackAction;
import com.example.streamdeck.StreamDeckApplication;
import com.example.streamdeck.model.DeckItem;
import com.example.streamdeck.model.DeckPage;
import com.example.streamdeck.model.DeckProfile;
import com.example.streamdeck.model.DeckState;
import com.example.streamdeck.model.Menu;

import java.util.List;

public class MenuManager {

    private static Menu rootMenu;
    private static Menu currentMenu;
    private static DeckState deckState;

    public static void setRootMenu(Menu menu) {
        setDeckState(DeckState.createDefault(menu));
    }

    public static void setDeckState(DeckState state) {
        deckState = state == null ? DeckState.createDefault(new Menu()) : state;
        deckState.normalize();
        rootMenu = deckState.getActivePage().getMenu();
        currentMenu = rootMenu;
    }

    public static DeckState getDeckState() {
        return deckState;
    }

    public static List<DeckProfile> getProfiles() {
        return deckState.getProfiles();
    }

    public static DeckProfile getActiveProfile() {
        return deckState.getActiveProfile();
    }

    public static DeckPage getActivePage() {
        return deckState.getActivePage();
    }

    public static void setActiveProfile(int index) {
        if (index < 0 || index >= deckState.getProfiles().size()) return;
        deckState.setActiveProfileIndex(index);
        deckState.setActivePageIndex(0);
        activateDeckSelection();
    }

    public static void setActivePage(int index) {
        if (index < 0 || index >= getActiveProfile().getPages().size()) return;
        deckState.setActivePageIndex(index);
        activateDeckSelection();
    }

    public static boolean addProfile(String name) {
        String normalizedName = normalizeName(name);
        if (normalizedName == null || nameExists(normalizedName, getProfiles().stream()
                .map(DeckProfile::getName).toList())) return false;

        DeckProfile profile = new DeckProfile(normalizedName);
        profile.addPage(new DeckPage("Seite 1", new Menu()));
        deckState.getProfiles().add(profile);
        deckState.setActiveProfileIndex(deckState.getProfiles().size() - 1);
        deckState.setActivePageIndex(0);
        activateDeckSelection();
        return true;
    }

    public static boolean renameActiveProfile(String name) {
        String normalizedName = normalizeName(name);
        DeckProfile activeProfile = getActiveProfile();
        List<String> otherNames = getProfiles().stream()
                .filter(profile -> profile != activeProfile)
                .map(DeckProfile::getName).toList();
        if (normalizedName == null || nameExists(normalizedName, otherNames)) return false;

        activeProfile.setName(normalizedName);
        saveDeckState();
        StreamDeckApplication.refreshDeckSelectors();
        return true;
    }

    public static boolean deleteActiveProfile() {
        if (getProfiles().size() <= 1) return false;

        int deletedIndex = deckState.getActiveProfileIndex();
        getProfiles().remove(deletedIndex);
        if (deletedIndex < deckState.getActiveProfileIndex()) {
            deckState.setActiveProfileIndex(deckState.getActiveProfileIndex() - 1);
        } else if (deletedIndex == deckState.getActiveProfileIndex()) {
            deckState.setActiveProfileIndex(Math.min(deletedIndex, getProfiles().size() - 1));
            deckState.setActivePageIndex(0);
        }
        activateDeckSelection();
        return true;
    }

    public static boolean addPage(String name) {
        String normalizedName = normalizeName(name);
        List<DeckPage> pages = getActiveProfile().getPages();
        if (normalizedName == null || nameExists(normalizedName,
                pages.stream().map(DeckPage::getName).toList())) return false;

        pages.add(new DeckPage(normalizedName, new Menu()));
        deckState.setActivePageIndex(pages.size() - 1);
        activateDeckSelection();
        return true;
    }

    public static boolean renameActivePage(String name) {
        String normalizedName = normalizeName(name);
        DeckPage activePage = getActivePage();
        List<String> otherNames = getActiveProfile().getPages().stream()
                .filter(page -> page != activePage)
                .map(DeckPage::getName).toList();
        if (normalizedName == null || nameExists(normalizedName, otherNames)) return false;

        activePage.setName(normalizedName);
        saveDeckState();
        StreamDeckApplication.refreshDeckSelectors();
        return true;
    }

    public static boolean deleteActivePage() {
        List<DeckPage> pages = getActiveProfile().getPages();
        if (pages.size() <= 1) return false;

        int deletedIndex = deckState.getActivePageIndex();
        pages.remove(deletedIndex);
        deckState.setActivePageIndex(Math.min(deletedIndex, pages.size() - 1));
        activateDeckSelection();
        return true;
    }

    private static String normalizeName(String name) {
        if (name == null || name.isBlank()) return null;
        return name.trim();
    }

    private static boolean nameExists(String name, List<String> names) {
        return names.stream().anyMatch(existing -> existing.equalsIgnoreCase(name));
    }

    private static void activateDeckSelection() {
        rootMenu = deckState.getActivePage().getMenu();
        currentMenu = rootMenu;
        StreamDeckApplication.refreshUI();
        StreamDeckApplication.refreshDeckSelectors();
        saveDeckState();
    }

    private static void saveDeckState() {
        MenuPersistence.saveState(deckState);
    }

    public static Menu getRootMenu() {
        return rootMenu;
    }

    public static void openMenu(Menu menu) {

        currentMenu = menu;

        // Slot 0 = Back wenn nicht Root
        if (menu != rootMenu) {
            currentMenu.setItem(0, new BackAction());
        }

        StreamDeckApplication.refreshUI();
    }


    public static void goBack() {
        currentMenu = rootMenu;
        StreamDeckApplication.refreshUI();
    }

    public static Menu getCurrentMenu() {
        return currentMenu;
    }

    public static boolean moveOrSwapItem(int sourceIndex, int targetIndex) {

        if (currentMenu == null) return false;
        if (sourceIndex == targetIndex) return false;
        if (sourceIndex < 0 || sourceIndex >= 12) return false;
        if (targetIndex < 0 || targetIndex >= 12) return false;

        DeckItem sourceItem = currentMenu.getItem(sourceIndex);
        DeckItem targetItem = currentMenu.getItem(targetIndex);

        if (sourceItem == null) return false;

        // BackAction schützen: nicht verschieben und nicht überschreiben
        if (sourceItem instanceof BackAction) return false;
        if (targetItem instanceof BackAction) return false;

        currentMenu.setItem(targetIndex, sourceItem);

        // Wenn Ziel leer war: verschieben
        // Wenn Ziel belegt war: tauschen
        currentMenu.setItem(sourceIndex, targetItem);

        MenuPersistence.save(rootMenu);
        StreamDeckApplication.refreshUI();

        return true;
    }
}

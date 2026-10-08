package com.example.streamdeck.model;

import java.util.ArrayList;
import java.util.List;

public class DeckState {

    private final List<DeckProfile> profiles = new ArrayList<>();
    private int activeProfileIndex;
    private int activePageIndex;

    public static DeckState createDefault(Menu initialMenu) {
        DeckState state = new DeckState();
        DeckProfile profile = new DeckProfile("Standard");
        profile.addPage(new DeckPage("Seite 1", initialMenu));
        state.profiles.add(profile);
        return state;
    }

    public List<DeckProfile> getProfiles() {
        return profiles;
    }

    public int getActiveProfileIndex() {
        return activeProfileIndex;
    }

    public int getActivePageIndex() {
        return activePageIndex;
    }

    public void setActiveProfileIndex(int index) {
        activeProfileIndex = index;
    }

    public void setActivePageIndex(int index) {
        activePageIndex = index;
    }

    public DeckProfile getActiveProfile() {
        return profiles.get(activeProfileIndex);
    }

    public DeckPage getActivePage() {
        return getActiveProfile().getPages().get(activePageIndex);
    }

    public void normalize() {
        profiles.removeIf(profile -> profile == null);
        if (profiles.isEmpty()) {
            profiles.add(new DeckProfile("Standard"));
        }
        for (DeckProfile profile : profiles) {
            profile.getPages().removeIf(page -> page == null);
            if (profile.getPages().isEmpty()) {
                profile.addPage(new DeckPage("Seite 1", new Menu()));
            }
        }
        activeProfileIndex = Math.max(0, Math.min(activeProfileIndex, profiles.size() - 1));
        List<DeckPage> activePages = getActiveProfile().getPages();
        activePageIndex = Math.max(0, Math.min(activePageIndex, activePages.size() - 1));
    }
}

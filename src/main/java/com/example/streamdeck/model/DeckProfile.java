package com.example.streamdeck.model;

import java.util.ArrayList;
import java.util.List;

public class DeckProfile {

    private String name;
    private final List<DeckPage> pages = new ArrayList<>();

    public DeckProfile(String name) {
        this.name = name == null || name.isBlank() ? "Profil" : name.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) this.name = name.trim();
    }

    public List<DeckPage> getPages() {
        return pages;
    }

    public void addPage(DeckPage page) {
        if (page != null) pages.add(page);
    }
}

package com.example.streamdeck.model;

public class DeckPage {

    private String name;
    private Menu menu;

    public DeckPage(String name, Menu menu) {
        this.name = name == null || name.isBlank() ? "Seite" : name.trim();
        this.menu = menu == null ? new Menu() : menu;
    }

    public String getName() {
        return name;
    }

    public Menu getMenu() {
        return menu;
    }

    public void setMenu(Menu menu) {
        this.menu = menu == null ? new Menu() : menu;
    }
}

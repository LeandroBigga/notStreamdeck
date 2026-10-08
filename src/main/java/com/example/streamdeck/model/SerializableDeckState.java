package com.example.streamdeck.model;

public class SerializableDeckState {
    public int version = 1;
    public int activeProfileIndex;
    public int activePageIndex;
    public SerializableProfile[] profiles;
}

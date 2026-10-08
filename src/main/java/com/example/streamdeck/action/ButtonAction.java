package com.example.streamdeck.action;

import com.example.streamdeck.model.DeckItem;

/**
 * Compatibility name for older actions. All executable deck entries now use
 * the DeckItem contract, including their UI label and optional icon.
 */
@Deprecated
public interface ButtonAction extends DeckItem {
    String getDescription();

    @Override
    default String getLabel() {
        return getDescription();
    }
}

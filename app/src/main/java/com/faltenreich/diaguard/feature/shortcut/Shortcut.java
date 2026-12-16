package com.faltenreich.diaguard.feature.shortcut;

import androidx.annotation.Nullable;

/** Screens of the diary that can be opened from outside. Leaving them leads back to the previous screen. */
public enum Shortcut {

    CREATE_ENTRY("com.faltenreich.diaguard.NEW_ENTRY"),
    EAT_FOOD("com.faltenreich.diaguard.EAT_FOOD"),
    CREATE_FOOD("com.faltenreich.diaguard.CREATE_FOOD"),
    SEARCH_FOOD("com.faltenreich.diaguard.SEARCH_FOOD"),
    OPEN_EXPORT("com.faltenreich.diaguard.OPEN_EXPORT"),
    OPEN_SETTINGS("com.faltenreich.diaguard.OPEN_SETTINGS");

    public final String action;

    Shortcut(String action) {
        this.action = action;
    }

    @Nullable
    static Shortcut forAction(@Nullable String action) {
        for (Shortcut shortcut : Shortcut.values()) {
            if (shortcut.action.equals(action)) {
                return shortcut;
            }
        }
        return null;
    }
}

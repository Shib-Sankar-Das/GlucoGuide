package com.faltenreich.diaguard;

import androidx.annotation.Nullable;

import java.util.Locale;

/** Placeholder for the picture of a person. */
final class Initials {

    private Initials() {
    }

    /** Returns up to two letters, for example "AR" for "Dr. Asha Roy". */
    static String of(@Nullable String name) {
        StringBuilder initials = new StringBuilder();
        for (String word : (name != null ? name : "").trim().split("[\\s.]+")) {
            boolean isTitle = word.equalsIgnoreCase("dr") || word.equalsIgnoreCase("prof");
            if (!word.isEmpty() && !isTitle && initials.codePointCount(0, initials.length()) < 2) {
                initials.appendCodePoint(word.codePointAt(0));
            }
        }
        return initials.length() > 0 ? initials.toString().toUpperCase(Locale.getDefault()) : "?";
    }
}

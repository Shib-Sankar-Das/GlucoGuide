package com.faltenreich.diaguard.shared.security;

import java.util.regex.Pattern;

/** Validation of user input before it is sent to Firebase or the prediction service. */
public final class InputValidator {

    public static final int MAX_EMAIL_LENGTH = 254;
    private static final int MIN_PASSWORD_LENGTH = 8;

    // Excludes "/", which would change the Firestore path when the address is used as a document id.
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");

    private InputValidator() {
    }

    public static boolean isEmail(String input) {
        return input != null && input.length() <= MAX_EMAIL_LENGTH && EMAIL.matcher(input).matches();
    }

    public static boolean isStrongPassword(String input) {
        if (input == null || input.length() < MIN_PASSWORD_LENGTH) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char character : input.toCharArray()) {
            hasLetter |= Character.isLetter(character);
            hasDigit |= Character.isDigit(character);
        }
        return hasLetter && hasDigit;
    }

    /** Returns the parsed number, or null if the input is not a number between min and max. */
    public static Float parseInRange(String input, float min, float max) {
        if (input == null) {
            return null;
        }
        try {
            float value = Float.parseFloat(input.trim());
            return value >= min && value <= max ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}

package com.faltenreich.diaguard.shared.security;

/**
 * Stops spreadsheet applications from running notes or tags as formulas when an exported CSV is opened.
 * Backups are not sanitized, since they must be restored unchanged.
 */
public final class CsvSanitizer {

    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private CsvSanitizer() {
    }

    public static String escape(String value) {
        if (value == null || value.isEmpty() || FORMULA_PREFIXES.indexOf(value.charAt(0)) < 0 || isNumber(value)) {
            return value;
        }
        return "'" + value;
    }

    public static String[] escape(String[] values) {
        String[] escaped = new String[values.length];
        for (int index = 0; index < values.length; index++) {
            escaped[index] = escape(values[index]);
        }
        return escaped;
    }

    private static boolean isNumber(String value) {
        return value.matches("[+-]\\d+([.,]\\d+)?");
    }
}

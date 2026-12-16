package com.faltenreich.diaguard;

import java.text.NumberFormat;
import java.util.Locale;

/** Prices of the catalogue, which are always in Indian rupees. */
final class Money {

    private Money() {
    }

    static String format(double amount) {
        // Compares whole paise, so that a sum like 0.1 + 0.2 does not count as a fraction
        boolean isWhole = Math.round(amount * 100) % 100 == 0;
        NumberFormat format = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        format.setMinimumFractionDigits(isWhole ? 0 : 2);
        format.setMaximumFractionDigits(isWhole ? 0 : 2);
        return "₹" + format.format(amount);
    }
}

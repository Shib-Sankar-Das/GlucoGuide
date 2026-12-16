package com.faltenreich.diaguard;

import androidx.annotation.Nullable;

/** Distinguishes the number of a product from the content of any other code. */
final class Barcode {

    private Barcode() {
    }

    /** EAN, UPC and GTIN consist of 8 to 14 digits. The number is part of a link, so nothing else may pass. */
    static boolean isProduct(@Nullable String code) {
        return code != null && code.matches("[0-9]{8,14}");
    }
}

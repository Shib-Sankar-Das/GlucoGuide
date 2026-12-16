package com.faltenreich.diaguard.shared.security;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class CsvSanitizerTest {

    @Test
    public void formulasAreEscaped() {
        assertEquals("'=HYPERLINK(\"https://x\")", CsvSanitizer.escape("=HYPERLINK(\"https://x\")"));
        assertEquals("'+cmd", CsvSanitizer.escape("+cmd"));
        assertEquals("'-cmd", CsvSanitizer.escape("-cmd"));
        assertEquals("'@SUM(A1)", CsvSanitizer.escape("@SUM(A1)"));
        assertEquals("'\t=1", CsvSanitizer.escape("\t=1"));
    }

    @Test
    public void ordinaryValuesAreUnchanged() {
        assertArrayEquals(
            new String[]{"Blood sugar", "120", "-1.5", "+3", "5 - 3", "", null},
            CsvSanitizer.escape(new String[]{"Blood sugar", "120", "-1.5", "+3", "5 - 3", "", null})
        );
        assertNull(CsvSanitizer.escape((String) null));
    }
}

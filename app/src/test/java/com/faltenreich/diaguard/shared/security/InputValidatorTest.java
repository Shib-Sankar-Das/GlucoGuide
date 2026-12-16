package com.faltenreich.diaguard.shared.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class InputValidatorTest {

    @Test
    public void emails() {
        assertTrue(InputValidator.isEmail("jane.doe+test@example.co.in"));
        assertFalse(InputValidator.isEmail(null));
        assertFalse(InputValidator.isEmail(""));
        assertFalse(InputValidator.isEmail("jane"));
        assertFalse(InputValidator.isEmail("jane@example"));
        assertFalse(InputValidator.isEmail("a b@example.com"));
    }

    @Test
    public void emailsThatWouldChangeTheDocumentPathAreRejected() {
        assertFalse(InputValidator.isEmail("a/ORDERS/b@example.com"));
        assertFalse(InputValidator.isEmail("../x@example.com"));
    }

    @Test(timeout = 1000)
    public void longEmailsAreRejectedQuickly() {
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < 200_000; i++) {
            input.append("a.");
        }
        assertFalse(InputValidator.isEmail(input.toString()));
    }

    @Test
    public void passwordsNeedLengthLettersAndDigits() {
        assertTrue(InputValidator.isStrongPassword("sugar2026"));
        assertFalse(InputValidator.isStrongPassword("sugar1"));
        assertFalse(InputValidator.isStrongPassword("sugarsugar"));
        assertFalse(InputValidator.isStrongPassword("1234567890"));
        assertFalse(InputValidator.isStrongPassword(null));
    }

    @Test
    public void numbersOutsideTheRangeAreRejected() {
        assertEquals(Float.valueOf(120), InputValidator.parseInRange("120", 1, 600));
        assertEquals(Float.valueOf(25.5f), InputValidator.parseInRange(" 25.5 ", 5, 100));
        assertNull(InputValidator.parseInRange("0", 1, 600));
        assertNull(InputValidator.parseInRange("-5", 1, 600));
        assertNull(InputValidator.parseInRange("99999999999999", 1, 600));
        assertNull(InputValidator.parseInRange("NaN", 1, 600));
        assertNull(InputValidator.parseInRange(".", 1, 600));
        assertNull(InputValidator.parseInRange("", 1, 600));
        assertNull(InputValidator.parseInRange(null, 1, 600));
    }
}

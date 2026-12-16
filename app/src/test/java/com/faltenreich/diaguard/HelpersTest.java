package com.faltenreich.diaguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Covers the small helpers of the screens for health services, nutrition and risk. */
public class HelpersTest {

    @Test
    public void onlyNumbersOfProductsAreBarcodes() {
        assertTrue(Barcode.isProduct("3017620422003"));
        assertTrue(Barcode.isProduct("12345678"));
        assertFalse(Barcode.isProduct(null));
        assertFalse(Barcode.isProduct(""));
        assertFalse(Barcode.isProduct("1234567"));
        assertFalse(Barcode.isProduct("123456789012345"));
        assertFalse(Barcode.isProduct("https://example.com/12345678"));
    }

    @Test
    public void barcodesCannotChangeThePathOfALink() {
        assertFalse(Barcode.isProduct("12345678/../x"));
        assertFalse(Barcode.isProduct("12345678?x=1"));
        assertFalse(Barcode.isProduct("12345678\n"));
        // Digits of other scripts
        assertFalse(Barcode.isProduct("١٢٣٤٥٦٧٨"));
    }

    @Test
    public void pricesShowPaiseOnlyIfNeeded() {
        assertEquals("₹72", Money.format(72));
        assertEquals("₹42.50", Money.format(42.5));
        assertEquals("₹0.30", Money.format(0.1 + 0.2));
        assertEquals("₹1", Money.format(0.1 + 0.2 + 0.7));
        assertEquals("₹1,234.50", Money.format(1234.5));
    }

    @Test
    public void initialsSkipTitles() {
        assertEquals("AR", Initials.of("Asha Roy"));
        assertEquals("AR", Initials.of("Dr. Asha Roy"));
        assertEquals("AR", Initials.of("Dr.Asha Roy"));
        assertEquals("MS", Initials.of("Prof. Dr. meera sen Gupta"));
        assertEquals("A", Initials.of("asha"));
    }

    @Test
    public void initialsAreNeverEmptyOrBroken() {
        assertEquals("?", Initials.of(null));
        assertEquals("?", Initials.of("   "));
        assertEquals("?", Initials.of("Dr."));
        assertEquals("😀T", Initials.of("😀 Test"));
    }

    @Test
    public void limitsBelongToTheRangeAboveThem() {
        assertEquals(RiskInsights.Level.LOW, RiskInsights.glucose(69.9f));
        assertEquals(RiskInsights.Level.NORMAL, RiskInsights.glucose(70));
        assertEquals(RiskInsights.Level.NORMAL, RiskInsights.glucose(139.9f));
        assertEquals(RiskInsights.Level.RAISED, RiskInsights.glucose(140));
        assertEquals(RiskInsights.Level.HIGH, RiskInsights.glucose(200));

        assertEquals(RiskInsights.Level.LOW, RiskInsights.bmi(18.4f));
        assertEquals(RiskInsights.Level.NORMAL, RiskInsights.bmi(18.5f));
        assertEquals(RiskInsights.Level.RAISED, RiskInsights.bmi(25));
        assertEquals(RiskInsights.Level.HIGH, RiskInsights.bmi(30));

        assertEquals(RiskInsights.Level.NORMAL, RiskInsights.bloodPressure(84));
        assertEquals(RiskInsights.Level.RAISED, RiskInsights.bloodPressure(85));
        assertEquals(RiskInsights.Level.HIGH, RiskInsights.bloodPressure(90));
    }

    @Test
    public void bodyMassIndexTakesCentimetres() {
        assertEquals(22.5f, RiskInsights.bmi(170, 65), .01f);
    }
}

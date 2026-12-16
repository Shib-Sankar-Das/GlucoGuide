package com.faltenreich.diaguard.shared.data.database.importing;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CsvImportTest {

    private static final String[] FOOD = {"de", "fr", "it", "en", "carbohydrates, available", "energy"};
    private static final String[] TAGS = {"en", "de", "fr", "es", "it"};

    @Test
    public void availableLanguagesAreFound() {
        assertEquals(0, CsvImport.getLanguageColumn("de", FOOD));
        assertEquals(2, CsvImport.getLanguageColumn("it", FOOD));
        assertEquals(3, CsvImport.getLanguageColumn("en", FOOD));
        assertEquals(0, CsvImport.getLanguageColumn("en", TAGS));
    }

    @Test
    public void languagesWithTheSameFirstLetterAreNotMixedUp() {
        assertEquals(3, CsvImport.getLanguageColumn("es", TAGS));
        assertEquals(3, CsvImport.getLanguageColumn("fil", FOOD));
        assertEquals(3, CsvImport.getLanguageColumn("in", FOOD));
    }

    @Test
    public void englishIsUsedForOtherLanguages() {
        assertEquals(3, CsvImport.getLanguageColumn("hi", FOOD));
        assertEquals(3, CsvImport.getLanguageColumn("bn", FOOD));
        assertEquals(0, CsvImport.getLanguageColumn("hi", TAGS));
    }
}

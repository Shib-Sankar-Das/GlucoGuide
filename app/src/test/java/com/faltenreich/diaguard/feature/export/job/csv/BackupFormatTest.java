package com.faltenreich.diaguard.feature.export.job.csv;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.faltenreich.diaguard.shared.data.database.entity.Food;

import org.joda.time.DateTimeZone;
import org.joda.time.LocalDateTime;
import org.junit.After;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class BackupFormatTest {

    private final DateTimeZone timeZone = DateTimeZone.getDefault();

    @After
    public void restoreTimeZone() {
        DateTimeZone.setDefault(timeZone);
    }

    @Test
    public void foodKeepsAllValues() {
        Food food = new Food();
        food.setName("Homemade dal");
        food.setBrand("Family recipe");
        food.setIngredients("Lentils, water");
        food.setCarbohydrates(12.5f);
        food.setEnergy(90f);
        food.setFat(2f);
        food.setFatSaturated(.5f);
        food.setFiber(4f);
        food.setProteins(6f);
        food.setSalt(.3f);
        food.setSodium(.12f);
        food.setSugar(1.5f);
        food.setLabels("Common food");
        food.setLanguageCode("en");
        food.setServerId("3017620422003");

        assertArrayEquals(food.getValuesForBackup(), Food.fromBackup(food.getValuesForBackup()).getValuesForBackup());
    }

    @Test
    public void missingValuesOfFoodStayMissing() {
        String[] values = new String[15];
        Arrays.fill(values, "");
        values[0] = "Water";
        values[3] = "0.0";

        Food food = Food.fromBackup(values);
        assertEquals(Float.valueOf(0), food.getCarbohydrates());
        assertNull(food.getBrand());
        assertNull(food.getSugar());
        assertNull(food.getLabels());
        assertNull(food.getServerId());
    }

    @Test
    public void foodOfPreviousVersionsIsStillReadable() {
        Food food = Food.fromBackup(new String[] { "Bread", "Bakery", "Flour", "49.0" });
        assertEquals("Bread", food.getName());
        assertEquals("Bakery", food.getBrand());
        assertEquals("Flour", food.getIngredients());
        assertEquals(Float.valueOf(49), food.getCarbohydrates());
        assertNull(food.getEnergy());
    }

    @Test
    public void entriesAreEqualIndependentOfTheOrderOfCategories() {
        String[] entry = { "entry", "2026-12-17 08:00:00", "Note" };
        String[] bloodSugar = { "measurement", "bloodsugar", "120.0" };
        String[] pulse = { "measurement", "pulse", "70.0" };
        assertEquals(
            CsvImport.describe(Arrays.asList(entry, bloodSugar, pulse)),
            CsvImport.describe(Arrays.asList(entry, pulse, bloodSugar)));
        assertNotEquals(
            CsvImport.describe(Arrays.asList(entry, bloodSugar)),
            CsvImport.describe(Arrays.asList(entry, pulse)));
        // A missing note is written as an empty text
        assertEquals(
            CsvImport.describe(Collections.singletonList(new String[] { "entry", null })),
            CsvImport.describe(Collections.singletonList(new String[] { "entry", "" })));
    }

    @Test
    public void timesThatDoNotExistInThisTimeZoneAreMoved() {
        DateTimeZone.setDefault(DateTimeZone.forID("Europe/Berlin"));
        // The clocks went forward at 02:00
        assertEquals(new LocalDateTime(2026, 3, 29, 3, 30), CsvImport.parseDateTime("2026-03-29 02:30:00").toLocalDateTime());
        assertEquals(new LocalDateTime(2026, 3, 29, 4, 30), CsvImport.parseDateTime("2026-03-29 04:30:00").toLocalDateTime());
    }
}

package com.faltenreich.diaguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

public class FoodRecognizerTest {

    private static final List<String> LABELS =
        Arrays.asList("__background__", "Taco", "/g/11b6", "Rice", "Soup", "Salad", "Bread", "Cake");

    @Test
    public void labelsMayContainCommas() throws IOException {
        String file = "id,name\n0,__background__\n1,Taco\n2,\"Rice, fried\"\n";
        assertEquals(
            Arrays.asList("__background__", "Taco", "Rice, fried"),
            FoodRecognizer.parseLabels(new BufferedReader(new StringReader(file))));
    }

    @Test
    public void everyOutputOfTheModelHasALabel() throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Paths.get("src/main/assets/food_v1_labels.csv"), StandardCharsets.UTF_8)) {
            List<String> labels = FoodRecognizer.parseLabels(reader);
            assertEquals(2024, labels.size());
            assertEquals("__background__", labels.get(0));
        }
    }

    @Test
    public void bestSuggestionComesFirstAndUnnamedOnesAreSkipped() {
        List<FoodRecognizer.Suggestion> suggestions = getSuggestions(10, 20, 255, 200, 3, 0, 0, 0);
        assertEquals(2, suggestions.size());
        assertEquals("Rice", suggestions.get(0).name);
        assertEquals(78, suggestions.get(0).percent);
        assertEquals("Taco", suggestions.get(1).name);
        assertEquals(8, suggestions.get(1).percent);
    }

    @Test
    public void photosWithoutFoodHaveNoSuggestions() {
        assertTrue(getSuggestions(200, 40, 0, 0, 0, 0, 0, 0).isEmpty());
        assertTrue(getSuggestions(0, 5, 5, 5, 5, 5, 5, 5).isEmpty());
    }

    @Test
    public void listIsShort() {
        assertEquals(5, getSuggestions(0, 40, 0, 40, 40, 40, 40, 40).size());
    }

    private static List<FoodRecognizer.Suggestion> getSuggestions(int... scores) {
        byte[] bytes = new byte[scores.length];
        for (int index = 0; index < scores.length; index++) {
            bytes[index] = (byte) scores[index];
        }
        return FoodRecognizer.getSuggestions(bytes, LABELS);
    }
}

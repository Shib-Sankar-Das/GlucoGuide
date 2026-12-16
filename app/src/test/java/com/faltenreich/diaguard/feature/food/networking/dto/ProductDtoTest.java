package com.faltenreich.diaguard.feature.food.networking.dto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.faltenreich.diaguard.shared.networking.NetworkTypeFloatAdapter;
import com.faltenreich.diaguard.shared.networking.NetworkTypeStringAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.junit.Test;

/** Open Food Facts answers with different types for the same field. */
public class ProductDtoTest {

    private final Gson gson = new GsonBuilder()
        .registerTypeAdapter(Float.class, new NetworkTypeFloatAdapter())
        .registerTypeAdapter(String.class, new NetworkTypeStringAdapter())
        .create();

    @Test
    public void readsAnswerOfTheSearch() {
        ProductDto product = gson.fromJson("{\"code\":\"3017620422003\",\"product_name\":\"Nutella\","
            + "\"brands\":[\"xx:dollar-general\",\"Ferrero\"],\"labels\":[],\"serving_quantity\":\"15\","
            + "\"nutriments\":{\"carbohydrates_100g\":\"57.5\",\"fat_100g\":30.9}}", ProductDto.class);
        assertTrue(product.isValid());
        assertEquals("3017620422003", product.getIdentifier());
        assertEquals("Dollar General, Ferrero", product.getBrand());
        assertNull(product.getLabels());
        assertEquals(Float.valueOf(15), product.getServingQuantity());
        assertEquals(Float.valueOf(57.5f), product.nutrients.carbohydrates);
        assertEquals(Float.valueOf(30.9f), product.nutrients.fat);
        assertNull(product.nutrients.sugar);
    }

    @Test
    public void sortKeyStaysTheIdentifierOfOldProducts() {
        assertEquals("1234", gson.fromJson("{\"sortkey\":1234,\"code\":\"5678\"}", ProductDto.class).getIdentifier());
        assertEquals("5678", gson.fromJson("{\"sortkey\":\"\",\"code\":\"5678\"}", ProductDto.class).getIdentifier());
        assertNull(gson.fromJson("{}", ProductDto.class).getIdentifier());
    }

    @Test
    public void unexpectedTypesDoNotBreakTheAnswer() {
        ProductDto product = gson.fromJson("{\"code\":{},\"product_name\":[\"A\",\"B\"],\"brands\":{\"a\":1},"
            + "\"serving_quantity\":\"a spoon\",\"nutriments\":{\"carbohydrates_100g\":\"\",\"sugars_100g\":[1]}}", ProductDto.class);
        assertEquals("A, B", product.name);
        assertNull(product.getIdentifier());
        assertNull(product.getBrand());
        assertNull(product.getServingQuantity());
        assertNull(product.nutrients.carbohydrates);
        assertNull(product.nutrients.sugar);
        assertFalse(product.isValid());
    }

    @Test
    public void productsWithoutNameOrCarbohydratesAreInvalid() {
        assertFalse(gson.fromJson("{}", ProductDto.class).isValid());
        assertFalse(gson.fromJson("{\"product_name\":\" \",\"nutriments\":{\"carbohydrates_100g\":1}}", ProductDto.class).isValid());
        assertFalse(gson.fromJson("{\"product_name\":\"Water\",\"nutriments\":{}}", ProductDto.class).isValid());
        assertTrue(gson.fromJson("{\"product_name\":\"Water\",\"nutriments\":{\"carbohydrates_100g\":0}}", ProductDto.class).isValid());
    }

    @Test
    public void namesOfBrandsKeepTheirSpelling() {
        assertEquals("M&M's, Coca-Cola", ProductDto.describeTags("M&M's,Coca-Cola"));
        assertEquals("Ben & Jerry's", ProductDto.describeTags("xx:Ben & Jerry's"));
        assertEquals("No Gluten", ProductDto.describeTags("en:no-gluten, "));
        assertNull(ProductDto.describeTags(null));
    }
}

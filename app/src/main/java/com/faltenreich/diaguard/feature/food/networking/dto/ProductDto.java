package com.faltenreich.diaguard.feature.food.networking.dto;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.shared.data.primitive.StringUtils;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.Locale;

/**
 * Created by Faltenreich on 23.09.2016.
 */
public class ProductDto {

    public static final String DATE_FORMAT = "yyyy-MM-dd";

    // Workaround: Sometimes a Number, sometimes a String
    @SerializedName("sortkey")
    private JsonElement sortKey;

    @SerializedName("code")
    private JsonElement barcode;

    @SerializedName("lang")
    public String languageCode;

    @SerializedName("product_name")
    public String name;

    @SerializedName("brands")
    private String brand;

    @SerializedName("ingredients_text")
    public String ingredients;

    @SerializedName("labels")
    private String labels;

    @SerializedName("nutriments")
    public NutrientsDto nutrients;

    @SerializedName("last_edit_dates_tags")
    public String[] lastEditDates;

    @SerializedName("image_front_url")
    public String imageUrl;

    @SerializedName("nutriscore_grade")
    public String nutriScore;

    @SerializedName("serving_quantity")
    private JsonElement servingQuantity;

    /** The sort key has been the identifier in the past, but most products do not have one anymore. */
    @Nullable
    public String getIdentifier() {
        String identifier = asString(sortKey);
        return identifier != null ? identifier : asString(barcode);
    }

    @Nullable
    public String getBrand() {
        return describeTags(brand);
    }

    @Nullable
    public String getLabels() {
        return describeTags(labels);
    }

    /** The search service answers with tags like "xx:dollar-general" instead of "Dollar General". */
    @Nullable
    static String describeTags(@Nullable String tags) {
        if (tags == null) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        for (String tag : tags.split(",")) {
            String name = tag.trim();
            if (name.matches("[a-z]{2}:.+")) {
                name = name.substring(3);
                if (name.equals(name.toLowerCase(Locale.ROOT))) {
                    name = capitalize(name.replace('-', ' '));
                }
            }
            if (!name.isEmpty()) {
                text.append(text.length() > 0 ? ", " : "").append(name);
            }
        }
        return text.toString();
    }

    private static String capitalize(String name) {
        StringBuilder text = new StringBuilder(name);
        for (int index = 0; index < text.length(); index++) {
            if (index == 0 || text.charAt(index - 1) == ' ') {
                text.setCharAt(index, Character.toUpperCase(text.charAt(index)));
            }
        }
        return text.toString();
    }

    /** Returns the amount in grams or millilitres, or null if it is unknown. */
    @Nullable
    public Float getServingQuantity() {
        try {
            String quantity = asString(servingQuantity);
            return quantity != null ? Float.valueOf(quantity) : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    @Nullable
    private static String asString(@Nullable JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return null;
        }
        String string = element.getAsJsonPrimitive().getAsString();
        return StringUtils.isBlank(string) ? null : string;
    }

    public boolean isValid() {
        return !StringUtils.isBlank(name) && nutrients != null && nutrients.carbohydrates != null;
    }
}

package com.faltenreich.diaguard.feature.entry.edit;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the input for a measurement that has not been stored yet, while the system recreates the page.
 */
public final class MeasurementState {

    private static final String CATEGORY = "category";
    private static final String VALUES = "values";
    private static final String FOOD_IDS = "foodIds";
    private static final String FOOD_AMOUNTS = "foodAmounts";

    private MeasurementState() {

    }

    @NonNull
    public static Bundle save(@NonNull Measurement measurement) {
        Bundle state = new Bundle();
        state.putString(CATEGORY, measurement.getCategory().name());
        state.putFloatArray(VALUES, measurement.getValues());
        if (measurement instanceof Meal) {
            List<FoodEaten> foodEatenList = ((Meal) measurement).getFoodEatenCache();
            long[] ids = new long[foodEatenList.size()];
            float[] amounts = new float[foodEatenList.size()];
            for (int index = 0; index < ids.length; index++) {
                FoodEaten foodEaten = foodEatenList.get(index);
                ids[index] = foodEaten.getFood() != null ? foodEaten.getFood().getId() : -1;
                amounts[index] = foodEaten.getAmountInGrams();
            }
            state.putLongArray(FOOD_IDS, ids);
            state.putFloatArray(FOOD_AMOUNTS, amounts);
        }
        return state;
    }

    @NonNull
    static Category getCategory(@NonNull Bundle state) {
        return Category.valueOf(state.getString(CATEGORY));
    }

    public static void restore(@NonNull Bundle state, @NonNull Measurement measurement) {
        measurement.setValues(state.getFloatArray(VALUES));
        if (measurement instanceof Meal) {
            Meal meal = (Meal) measurement;
            meal.setFoodEatenCache(restoreFood(state, meal));
        }
    }

    @NonNull
    private static List<FoodEaten> restoreFood(@NonNull Bundle state, @NonNull Meal meal) {
        List<FoodEaten> foodEatenList = new ArrayList<>();
        long[] ids = state.getLongArray(FOOD_IDS);
        float[] amounts = state.getFloatArray(FOOD_AMOUNTS);
        if (ids != null && amounts != null) {
            for (int index = 0; index < ids.length; index++) {
                Food food = ids[index] > 0 ? FoodDao.getInstance().getById(ids[index]) : null;
                if (food != null) {
                    FoodEaten foodEaten = new FoodEaten();
                    foodEaten.setMeal(meal);
                    foodEaten.setFood(food);
                    foodEaten.setAmountInGrams(amounts[index]);
                    foodEatenList.add(foodEaten);
                }
            }
        }
        return foodEatenList;
    }
}

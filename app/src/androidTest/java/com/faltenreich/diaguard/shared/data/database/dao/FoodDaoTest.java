package com.faltenreich.diaguard.shared.data.database.dao;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class FoodDaoTest {

    @Rule public final TestRule dataCleanUp = new CleanUpData();

    @Test
    public void deletingUnusedCommonFood_shouldKeepCustomFoodAndFoodOfMeals() {
        Food custom = createFood("Custom", null);
        Food commonOfMeal = createFood("Common and eaten", "Common food");
        Food common = createFood("Common", "Common food");

        FoodEaten foodEaten = new FoodEaten();
        foodEaten.setFood(commonOfMeal);
        foodEaten.setAmountInGrams(100);
        FoodEatenDao.getInstance().createOrUpdate(foodEaten);

        FoodDao.getInstance().deleteUnusedCommon();

        Assert.assertNotNull(FoodDao.getInstance().getById(custom.getId()));
        Assert.assertNotNull(FoodDao.getInstance().getById(commonOfMeal.getId()));
        Assert.assertNull(FoodDao.getInstance().getById(common.getId()));
    }

    private Food createFood(String name, String labels) {
        Food food = new Food();
        food.setName(name);
        food.setLabels(labels);
        food.setLanguageCode("en");
        food.setCarbohydrates(10f);
        return FoodDao.getInstance().createOrUpdate(food);
    }
}

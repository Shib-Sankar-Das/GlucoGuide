package com.faltenreich.diaguard.feature.calculator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.faltenreich.diaguard.feature.preference.data.MealFactorUnit;

import org.junit.Test;

public class BolusTest {

    private static final float DELTA = .001f;

    @Test
    public void addsMealAndCorrection() {
        Bolus bolus = Bolus.calculate(250, 120, 40, 60, 1, MealFactorUnit.CARBOHYDRATES_UNIT);
        assertEquals(6, bolus.getMeal(), DELTA);
        assertEquals(3.25f, bolus.getCorrection(), DELTA);
        assertEquals(9.25f, bolus.getTotal(), DELTA);
        assertTrue(bolus.isNeeded());
    }

    @Test
    public void mealDependsOnTheUnitOfTheFactor() {
        assertEquals(12, Bolus.calculate(120, 120, 40, 60, 2, MealFactorUnit.CARBOHYDRATES_UNIT).getMeal(), DELTA);
        assertEquals(60 * .0833f * 2, Bolus.calculate(120, 120, 40, 60, 2, MealFactorUnit.BREAD_UNITS).getMeal(), DELTA);
    }

    @Test
    public void bloodSugarBelowTheTargetReducesTheInsulinForAMeal() {
        Bolus bolus = Bolus.calculate(80, 120, 40, 60, 1, MealFactorUnit.CARBOHYDRATES_UNIT);
        assertEquals(-1, bolus.getCorrection(), DELTA);
        assertEquals(5, bolus.getTotal(), DELTA);
        assertTrue(bolus.isNeeded());
    }

    @Test
    public void negativeInsulinIsNotNeeded() {
        assertFalse(Bolus.calculate(80, 120, 40, 0, 1, MealFactorUnit.CARBOHYDRATES_UNIT).isNeeded());
        assertFalse(Bolus.calculate(120, 120, 40, 0, 1, MealFactorUnit.CARBOHYDRATES_UNIT).isNeeded());
        assertFalse(Bolus.calculate(80, 120, 10, 30, 1, MealFactorUnit.CARBOHYDRATES_UNIT).isNeeded());
    }

    @Test
    public void personalLimitCanOnlyRaiseTheWarning() {
        assertTrue(Bolus.isLow(69, 60));
        assertFalse(Bolus.isLow(70, 60));
        assertTrue(Bolus.isLow(75, 80));
        assertFalse(Bolus.isLow(80, 80));
    }
}

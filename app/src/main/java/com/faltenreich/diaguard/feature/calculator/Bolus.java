package com.faltenreich.diaguard.feature.calculator;

import com.faltenreich.diaguard.feature.preference.data.MealFactorUnit;

/** Insulin for a meal and for correcting the blood sugar, values are in the default units mg/dL, gram and IU */
final class Bolus {

    /** Below 70 mg/dL blood sugar counts as low and must be treated first, whatever personal limit is set */
    private static final float LOW_BLOOD_SUGAR = 70;

    private final float meal;
    private final float correction;

    private Bolus(float meal, float correction) {
        this.meal = meal;
        this.correction = correction;
    }

    static Bolus calculate(
        float bloodSugar,
        float targetValue,
        float correctionFactor,
        float carbohydrates,
        float mealFactor,
        MealFactorUnit mealFactorUnit
    ) {
        float meal = carbohydrates > 0 ? carbohydrates * mealFactorUnit.factor * mealFactor : 0;
        float correction = (bloodSugar - targetValue) / correctionFactor;
        return new Bolus(meal, correction);
    }

    static boolean isLow(float bloodSugar, float personalLimit) {
        return bloodSugar < Math.max(personalLimit, LOW_BLOOD_SUGAR);
    }

    float getMeal() {
        return meal;
    }

    /** Negative if the blood sugar is below the target value */
    float getCorrection() {
        return correction;
    }

    float getTotal() {
        return meal + correction;
    }

    /** A negative sum must never be stored, because nobody can take back insulin */
    boolean isNeeded() {
        return getTotal() > 0;
    }
}

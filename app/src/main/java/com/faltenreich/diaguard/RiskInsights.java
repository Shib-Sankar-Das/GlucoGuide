package com.faltenreich.diaguard;

/**
 * Compares the entered values with common reference ranges for adults. This is independent of the prediction.
 *
 * Sources: World Health Organization (glucose tolerance test, body mass index), European Society of Hypertension
 * (diastolic blood pressure) and American Diabetes Association (low blood sugar).
 */
final class RiskInsights {

    enum Level {
        LOW, NORMAL, RAISED, HIGH
    }

    private RiskInsights() {
    }

    /** @param mgDl Blood sugar two hours after drinking a glucose solution */
    static Level glucose(float mgDl) {
        return rate(mgDl, 70, 140, 200);
    }

    static Level bmi(float bmi) {
        return rate(bmi, 18.5f, 25, 30);
    }

    static Level bloodPressure(float diastolic) {
        return rate(diastolic, 60, 85, 90);
    }

    /** Every limit belongs to the range above it. */
    private static Level rate(float value, float normal, float raised, float high) {
        if (value < normal) {
            return Level.LOW;
        }
        if (value < raised) {
            return Level.NORMAL;
        }
        return value < high ? Level.RAISED : Level.HIGH;
    }

    static float bmi(float heightInCm, float weightInKg) {
        float heightInMeters = heightInCm / 100;
        return weightInKg / (heightInMeters * heightInMeters);
    }
}

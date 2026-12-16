package com.faltenreich.diaguard.feature.food.edit;

import android.annotation.SuppressLint;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.faltenreich.diaguard.shared.view.edittext.StickyHintInputView;

@SuppressLint("ViewConstructor")
public class NutrientInputView extends StickyHintInputView {

    private final Food.Nutrient nutrient;
    private final Float initialValue;

    public NutrientInputView(Context context, @NonNull Food.Nutrient nutrient, @Nullable Float value) {
        super(context);
        this.nutrient = nutrient;
        this.initialValue = value;
        init();
    }

    @NonNull
    public Food.Nutrient getNutrient() {
        return nutrient;
    }

    @Nullable
    public Float getValue() {
        return getEditText().getNumber();
    }

    /**
     * Carbohydrates are required, since a missing value would be calculated as 0 g in meals and for insulin
     */
    public boolean isValid() {
        String text = getText().trim();
        Float value = getValue();
        if (text.isEmpty()) {
            if (nutrient == Food.Nutrient.CARBOHYDRATES) {
                setError(getContext().getString(R.string.validator_value_empty));
                return false;
            }
        } else if (value == null) {
            setError(getContext().getString(R.string.validator_value_number));
            return false;
        } else if (value < 0 || value > nutrient.getMaximumPer100g()) {
            setError(getContext().getString(R.string.validator_value_unrealistic));
            return false;
        }
        return true;
    }

    public void setValue(float value) {
        getEditText().setText(FloatUtils.parseFloat(value));
    }

    private void init() {
        setHint(String.format("%s %s %s",
            nutrient.getLabel(getContext()),
            getContext().getString(R.string.in),
            getContext().getString(nutrient.getUnitResId())
        ));
        if (initialValue != null && initialValue >= 0) {
            setValue(initialValue);
        }
    }
}

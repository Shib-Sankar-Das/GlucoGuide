package com.faltenreich.diaguard.feature.food.edit;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.shared.data.database.entity.Food;

import java.util.HashMap;
import java.util.Map;

public class NutrientInputLayout extends LinearLayout {

    /** Differs from the ids in resources (0x7f......) and from generated ids, which start with 1 */
    private static final int FIRST_VIEW_ID = 0x00f00d00;

    public NutrientInputLayout(Context context) {
        super(context);
    }

    public NutrientInputLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public NutrientInputLayout(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void clearNutrients() {
        removeAllViews();
    }

    public void addNutrient(@NonNull Food.Nutrient nutrient, @Nullable Float value) {
        NutrientInputView view = new NutrientInputView(getContext(), nutrient, value);
        // The system keeps the input only for views with an id, for example when it recreates the page
        view.setId(FIRST_VIEW_ID + nutrient.ordinal());
        addView(view);
    }

    /** Stops at the first invalid value, so that its explanation stays visible */
    public boolean isValid() {
        for (int index = 0; index < getChildCount(); index++) {
            View view = getChildAt(index);
            if (view instanceof NutrientInputView && !((NutrientInputView) view).isValid()) {
                return false;
            }
        }
        return true;
    }

    public Map<Food.Nutrient, Float> getValues() {
        Map<Food.Nutrient, Float> values = new HashMap<>();
        for (int index = 0; index < getChildCount(); index++) {
            View view = getChildAt(index);
            if (view instanceof NutrientInputView) {
                NutrientInputView nutrientInputView = (NutrientInputView) view;
                values.put(nutrientInputView.getNutrient(), nutrientInputView.getValue());
            }
        }
        return values;
    }
}
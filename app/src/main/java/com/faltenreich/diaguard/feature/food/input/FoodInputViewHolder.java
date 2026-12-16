package com.faltenreich.diaguard.feature.food.input;

import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.databinding.ListItemMeasurementMealFoodItemBinding;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.faltenreich.diaguard.shared.event.Events;
import com.faltenreich.diaguard.shared.event.ui.FoodEatenRemovedEvent;
import com.faltenreich.diaguard.shared.event.ui.FoodEatenUpdatedEvent;
import com.faltenreich.diaguard.shared.view.picker.NumberPickerDialog;
import com.faltenreich.diaguard.shared.view.recyclerview.viewholder.BaseViewHolder;
import com.faltenreich.diaguard.shared.view.resource.ColorUtils;
import com.google.android.material.button.MaterialButton;

/**
 * Created by Faltenreich on 03.10.2016.
 */

class FoodInputViewHolder extends BaseViewHolder<ListItemMeasurementMealFoodItemBinding, FoodEaten> {

    FoodInputViewHolder(ViewGroup parent) {
        super(parent, R.layout.list_item_measurement_meal_food_item);
        initLayout();
    }

    @Override
    protected ListItemMeasurementMealFoodItemBinding createBinding(View view) {
        return ListItemMeasurementMealFoodItemBinding.bind(view);
    }

    private void initLayout() {
        getBinding().amountButton.setOnClickListener(view -> showNumberPicker());
        getBinding().deleteButton.setOnClickListener(view -> deleteFood());
    }

    @Override
    protected void onBind(FoodEaten item) {
        Food food = item.getFood();

        getBinding().nameLabel.setText(food.getName());
        getBinding().valueLabel.setText(String.format("%s %s",
            food.getValueForUi(),
            PreferenceStore.getInstance().getLabelForMealPer100g(getContext()))
        );
        getBinding().deleteButton.setContentDescription(String.format(getContext().getString(R.string.remove_placeholder), food.getName()));

        boolean isSet = item.isValid();
        String text = isSet ?
            String.format("%s %s", FloatUtils.parseFloat(item.getAmountInGrams()), getContext().getString(R.string.grams_milliliters_acronym)) :
            getContext().getString(R.string.amount);
        int backgroundColor = isSet ? ColorUtils.getBackgroundTertiary(getContext()) : ColorUtils.getPrimaryColor(getContext());
        int textColor = isSet ? ColorUtils.getTextColorPrimary(getContext()) : ContextCompat.getColor(getContext(), R.color.care_on_primary);
        MaterialButton amountButton = getBinding().amountButton;
        amountButton.setText(text);
        amountButton.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));
        amountButton.setTextColor(textColor);
    }

    private void showNumberPicker() {
        FoodEaten foodEaten = getItem();
        new NumberPickerDialog(getContext(), R.string.amount_food, R.string.grams_milliliters_acronym, 1, 10_000, number -> {
            foodEaten.setAmountInGrams(number);
            Events.post(new FoodEatenUpdatedEvent(foodEaten, getAdapterPosition()));
        })
            .setInitialValue(foodEaten.isValid() ? Math.round(foodEaten.getAmountInGrams()) : 0)
            .setSuggestions(50, 100, 150, 200, 250)
            .setPreview(number -> describeCarbohydrates(foodEaten.getFood(), number))
            .show();
    }

    private String describeCarbohydrates(Food food, int amountInGrams) {
        PreferenceStore preferences = PreferenceStore.getInstance();
        float carbohydrates = food.getCarbohydrates() * amountInGrams / 100;
        return String.format("%s %s",
            FloatUtils.parseFloat(preferences.formatDefaultToCustomUnit(Category.MEAL, carbohydrates)),
            preferences.getUnitName(Category.MEAL));
    }

    private void deleteFood() {
        Events.post(new FoodEatenRemovedEvent(getItem(), getAdapterPosition()));
    }
}

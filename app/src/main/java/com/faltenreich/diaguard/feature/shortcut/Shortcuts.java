package com.faltenreich.diaguard.feature.shortcut;

import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.faltenreich.diaguard.feature.entry.edit.EntryEditFragment;
import com.faltenreich.diaguard.feature.export.ExportFragment;
import com.faltenreich.diaguard.feature.food.edit.FoodEditFragment;
import com.faltenreich.diaguard.feature.food.search.FoodSearchFragment;
import com.faltenreich.diaguard.feature.navigation.Navigating;
import com.faltenreich.diaguard.feature.preference.overview.PreferenceOverviewFragment;

public class Shortcuts {

    public static final String EXTRA_FOOD_ID = "foodId";
    public static final String EXTRA_AMOUNT_IN_GRAMS = "amountInGrams";

    /** Returns the shortcut that has been opened, or null if the intent does not contain any. */
    @Nullable
    public static Shortcut handleShortcut(Navigating navigating, @Nullable Intent intent) {
        Shortcut shortcut = intent != null ? Shortcut.forAction(intent.getAction()) : null;
        if (shortcut != null) {
            navigating.openFragment(createFragment(shortcut, intent), true);
        }
        return shortcut;
    }

    private static Fragment createFragment(Shortcut shortcut, Intent intent) {
        switch (shortcut) {
            case EAT_FOOD: return EntryEditFragment.newInstance(
                intent.getLongExtra(EXTRA_FOOD_ID, -1),
                intent.getIntExtra(EXTRA_AMOUNT_IN_GRAMS, 0)
            );
            case CREATE_FOOD: return new FoodEditFragment();
            case SEARCH_FOOD: return FoodSearchFragment.newInstance();
            case OPEN_EXPORT: return new ExportFragment();
            case OPEN_SETTINGS: return new PreferenceOverviewFragment();
            default: return new EntryEditFragment();
        }
    }
}

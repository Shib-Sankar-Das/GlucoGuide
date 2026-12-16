package com.faltenreich.diaguard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityScannerBinding;
import com.faltenreich.diaguard.databinding.ItemNutrientBinding;
import com.faltenreich.diaguard.feature.food.networking.OpenFoodFactsService;
import com.faltenreich.diaguard.feature.food.networking.dto.ProductDto;
import com.faltenreich.diaguard.feature.navigation.MainActivity;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.feature.shortcut.Shortcut;
import com.faltenreich.diaguard.feature.shortcut.Shortcuts;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.faltenreich.diaguard.shared.security.DiaryAccess;
import com.faltenreich.diaguard.shared.security.SafeLink;

import java.util.Locale;

/**
 * Nutrition values of a scanned product or of food from the database. Codes of anything else, for example links,
 * are shown as text.
 */
public class ScannerActivity extends CareActivity<ActivityScannerBinding> {

    static final String EXTRA_BARCODE = "barcode";
    static final String EXTRA_FOOD_ID = "food";
    private static final String STATE_PORTION = "portion";
    private static final int DEFAULT_PORTION = 100;
    private static final int[] PORTIONS = { 30, 50, 100, 150, 200 };

    private ListState state;
    private Food food;
    private int portion = DEFAULT_PORTION;

    @Override
    protected ActivityScannerBinding createBinding(LayoutInflater inflater) {
        return ActivityScannerBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityScannerBinding binding = getBinding();
        state = new ListState(binding.state, binding.content);
        if (savedInstanceState != null) {
            portion = savedInstanceState.getInt(STATE_PORTION, DEFAULT_PORTION);
        }
        binding.portion.addOnChangeListener((slider, value, fromUser) -> {
            portion = Math.round(value);
            if (fromUser) {
                binding.portions.clearCheck();
            }
            showPortion();
        });
        binding.save.setOnClickListener(view -> save(() -> showMessage(R.string.facts_saved)));
        binding.addToDiary.setOnClickListener(view -> addToDiary());

        String code = getIntent().getStringExtra(EXTRA_BARCODE);
        long foodId = getIntent().getLongExtra(EXTRA_FOOD_ID, -1);
        if (foodId != -1) {
            state.showLoading();
            load(() -> FoodDao.getInstance().getById(foodId), food -> {
                if (food != null) {
                    showFood(food, null);
                } else {
                    state.showError(this::finish);
                }
            });
        } else if (Barcode.isProduct(code)) {
            loadProduct(code);
        } else {
            showCode(code != null ? code : "");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PORTION, portion);
    }

    private void loadProduct(String barcode) {
        state.showLoading();
        OpenFoodFactsService.getInstance().getProduct(barcode, new OpenFoodFactsService.ProductCallback() {
            @Override
            public void onFound(ProductDto product) {
                load(() -> FoodDao.getInstance().read(product), food -> {
                    if (food != null) {
                        showFood(food, product);
                    } else {
                        showIncomplete(product);
                    }
                });
            }

            @Override
            public void onUnknown() {
                showUnknown(barcode);
            }

            @Override
            public void onError() {
                // Products that have been saved before are also available without a connection
                load(() -> FoodDao.getInstance().getByServerId(barcode), food -> {
                    if (food != null) {
                        showFood(food, null);
                    } else {
                        state.showError(() -> loadProduct(barcode));
                    }
                });
            }
        });
    }

    private void showUnknown(String barcode) {
        if (!isDestroyed()) {
            state.showMessage(R.drawable.care_ic_no_food, getString(R.string.facts_unknown),
                getString(R.string.facts_unknown_text, barcode), R.string.facts_add_food, () -> openDiary(Shortcut.CREATE_FOOD));
        }
    }

    private void showIncomplete(ProductDto product) {
        String name = product.name != null && !product.name.trim().isEmpty() ? product.name : getString(R.string.facts_unknown);
        state.showMessage(R.drawable.care_ic_no_food, name,
            getString(R.string.facts_incomplete_text), R.string.facts_add_food, () -> openDiary(Shortcut.CREATE_FOOD));
    }

    private void showCode(String code) {
        ActivityScannerBinding binding = getBinding();
        binding.state.getRoot().setVisibility(View.GONE);
        binding.code.setVisibility(View.VISIBLE);
        binding.codeText.setText(code);
        binding.openLink.setVisibility(SafeLink.httpsOrNull(code) != null ? View.VISIBLE : View.GONE);
        binding.openLink.setOnClickListener(view ->
            confirm(R.string.code_open, getString(R.string.code_open_text, code), R.string.code_open, () -> Links.web(this, code)));
        binding.copyCode.setOnClickListener(view -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(getString(R.string.code_title), code));
            showMessage(R.string.code_copied);
        });
    }

    private void showFood(Food food, @Nullable ProductDto product) {
        this.food = food;
        ActivityScannerBinding binding = getBinding();
        state.showContent();
        binding.bottomBar.setVisibility(View.VISIBLE);
        CatalogueImage.load(binding.image, product != null ? product.imageUrl : null, R.drawable.care_placeholder_food);
        binding.name.setText(food.getName());
        setTextOrHide(binding.brand, food.getBrand());
        showNutriScore(product != null ? product.nutriScore : null);
        showPortions(product != null ? product.getServingQuantity() : null);
        binding.portion.setValue(portion);
        showPortion();
        showNutrients();
        boolean hasIngredients = food.getIngredients() != null && !food.getIngredients().trim().isEmpty();
        binding.ingredientsTitle.setVisibility(hasIngredients ? View.VISIBLE : View.GONE);
        setTextOrHide(binding.ingredients, food.getIngredients());
        binding.source.setVisibility(food.isBrandedFood() ? View.VISIBLE : View.GONE);
        showSaved();
    }

    private static void setTextOrHide(TextView view, @Nullable String text) {
        view.setText(text);
        view.setVisibility(text != null && !text.trim().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showNutriScore(@Nullable String grade) {
        ActivityScannerBinding binding = getBinding();
        if (grade == null || !grade.matches("[a-eA-E]")) {
            binding.nutriScore.setVisibility(View.GONE);
            return;
        }
        String letter = grade.toUpperCase(Locale.ROOT);
        Tone tone = letter.compareTo("C") < 0 ? Tone.GOOD : letter.equals("C") ? Tone.WARNING : Tone.BAD;
        tone.applyTo(binding.nutriScore, getString(R.string.facts_nutri_score, letter));
    }

    private void showPortions(@Nullable Float serving) {
        getBinding().portions.removeAllViews();
        if (serving != null && serving >= 5 && serving <= 500) {
            int rounded = Math.round(serving / 5) * 5;
            addPortion(getString(R.string.facts_serving, rounded), rounded);
        }
        for (int grams : PORTIONS) {
            addPortion(getString(R.string.facts_grams, grams), grams);
        }
    }

    private void addPortion(String text, int grams) {
        addChip(getBinding().portions, text, () -> getBinding().portion.setValue(grams));
    }

    private void showPortion() {
        if (food == null) {
            return;
        }
        ActivityScannerBinding binding = getBinding();
        PreferenceStore preferences = PreferenceStore.getInstance();
        binding.portionText.setText(getString(R.string.facts_grams, portion));
        // The diary may also count in bread or carbohydrate units
        boolean isInGrams = preferences.formatDefaultToCustomUnit(Category.MEAL, 1) == 1;
        binding.carbs.setText(String.format("%s %s",
            preferences.getMeasurementForUi(Category.MEAL, food.getCarbohydrates() * portion / 100),
            isInGrams ? getString(R.string.grams_acronym) : preferences.getUnitAcronym(Category.MEAL)));
        boolean hasEnergy = FloatUtils.isValid(food.getEnergy()) && food.getEnergy() >= 0;
        binding.energy.setText(hasEnergy
            ? Math.round(food.getEnergy() * portion / 100) + " " + getString(R.string.energy_acronym)
            : getString(R.string.placeholder));
    }

    private void showNutrients() {
        getBinding().nutrients.removeAllViews();
        for (Food.Nutrient nutrient : Food.Nutrient.values()) {
            Float value = nutrient.getValue(food);
            // Missing values are stored as negative number
            if (value == null || value < 0) {
                continue;
            }
            ItemNutrientBinding item = ItemNutrientBinding.inflate(getLayoutInflater(), getBinding().nutrients, true);
            item.label.setText(nutrient.getLabel(this));
            item.value.setText(FloatUtils.parseFloat(value) + " " + getString(nutrient.getUnitResId()));
            boolean isShare = nutrient.getUnitResId() == R.string.grams_acronym;
            item.share.setVisibility(isShare ? View.VISIBLE : View.GONE);
            item.share.setProgressCompat(Math.round(value * 10), true);
        }
    }

    private void showSaved() {
        boolean isSaved = food.isPersisted() && !food.isDeleted();
        getBinding().save.setEnabled(!isSaved);
        getBinding().save.setText(isSaved ? R.string.facts_is_saved : R.string.facts_save);
    }

    /** Stores the food in the database of the diary, where it can be found by the food search. */
    private void save(Runnable onSaved) {
        if (DiaryAccess.check(this) != DiaryAccess.Result.GRANTED) {
            showDiaryLocked();
            return;
        }
        if (food.isPersisted() && !food.isDeleted()) {
            onSaved.run();
            return;
        }
        food.setDeletedAt(null);
        load(() -> FoodDao.getInstance().createOrUpdate(food), saved -> {
            if (saved != null) {
                food = saved;
                showSaved();
                onSaved.run();
            } else {
                showMessage(R.string.error_save);
            }
        });
    }

    private void addToDiary() {
        save(() -> openDiary(new Intent(this, MainActivity.class)
            .setAction(Shortcut.EAT_FOOD.action)
            .putExtra(Shortcuts.EXTRA_FOOD_ID, food.getId())
            .putExtra(Shortcuts.EXTRA_AMOUNT_IN_GRAMS, portion)));
    }
}

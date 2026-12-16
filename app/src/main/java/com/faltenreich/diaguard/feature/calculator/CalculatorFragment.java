package com.faltenreich.diaguard.feature.calculator;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.databinding.FragmentCalculatorBinding;
import com.faltenreich.diaguard.feature.entry.edit.EntryEditFragment;
import com.faltenreich.diaguard.feature.food.input.FoodInputView;
import com.faltenreich.diaguard.feature.food.search.FoodSearchFragment;
import com.faltenreich.diaguard.feature.entry.edit.MeasurementState;
import com.faltenreich.diaguard.feature.navigation.FabDescribing;
import com.faltenreich.diaguard.feature.navigation.FabDescription;
import com.faltenreich.diaguard.feature.navigation.FabProperties;
import com.faltenreich.diaguard.feature.navigation.ToolbarDescribing;
import com.faltenreich.diaguard.feature.navigation.ToolbarProperties;
import com.faltenreich.diaguard.feature.preference.data.MealFactorUnit;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.dao.MeasurementDao;
import com.faltenreich.diaguard.shared.data.database.entity.BloodSugar;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Insulin;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.faltenreich.diaguard.shared.data.validation.Validator;
import com.faltenreich.diaguard.shared.event.Events;
import com.faltenreich.diaguard.shared.event.data.EntryAddedEvent;
import com.faltenreich.diaguard.shared.event.preference.BloodSugarPreferenceChangedEvent;
import com.faltenreich.diaguard.shared.event.preference.FactorChangedEvent;
import com.faltenreich.diaguard.shared.event.preference.MealFactorUnitChangedEvent;
import com.faltenreich.diaguard.shared.event.preference.UnitChangedEvent;
import com.faltenreich.diaguard.shared.event.ui.FoodSearchEvent;
import com.faltenreich.diaguard.shared.view.edittext.StickyHintInputView;
import com.faltenreich.diaguard.shared.view.fragment.BaseFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Faltenreich on 10.09.2016.
 */
public class CalculatorFragment extends BaseFragment<FragmentCalculatorBinding> implements ToolbarDescribing, FabDescribing {

    private static final String STATE_MEAL = "meal";

    private Meal meal;

    @Override
    protected FragmentCalculatorBinding createBinding(LayoutInflater layoutInflater) {
        return FragmentCalculatorBinding.inflate(layoutInflater);
    }

    @Override
    public ToolbarProperties getToolbarProperties() {
        return new ToolbarProperties.Builder()
            .setTitle(getContext(), R.string.calculator)
            .build();
    }

    @Override
    public FabDescription getFabDescription() {
        return new FabDescription(FabProperties.confirmButton(R.string.calculate, view -> calculate()), false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        meal = new Meal();
        if (savedInstanceState != null) {
            MeasurementState.restore(savedInstanceState.getBundle(STATE_MEAL), meal);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBundle(STATE_MEAL, MeasurementState.save(meal));
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        boolean isSetup = getBinding().bloodsugarTargetInput.getText().isEmpty();
        if (isSetup) {
            update();
        }
        getBinding().foodInputView.setMeal(meal);
    }

    @Override
    public void onResume() {
        super.onResume();
        Events.register(this);
    }

    @Override
    public void onDestroy() {
        Events.unregister(this);
        super.onDestroy();
    }

    private void update() {
        updateTargetValue();
        updateCorrectionValue();
        updateMealFactor();
    }

    private void clearInput() {
        getBinding().bloodsugarCurrentInput.setText(null);
        getBinding().bloodsugarTargetInput.setText(null);
        getBinding().correctionInput.setText(null);
        getBinding().foodInputView.clear();
        getBinding().factorInput.setText(null);
    }

    private void updateTargetValue() {
        getBinding().bloodsugarTargetInput.setText(PreferenceStore.getInstance().getMeasurementForUi(
            Category.BLOODSUGAR,
            PreferenceStore.getInstance().getTargetValue()));
    }

    private void updateCorrectionValue() {
        getBinding().correctionInput.setText(PreferenceStore.getInstance().getMeasurementForUi(
            Category.BLOODSUGAR,
            PreferenceStore.getInstance().getCorrectionFactorForHour(
                DateTime.now().getHourOfDay())));
    }

    private void updateMealFactor() {
        StickyHintInputView factorInput = getBinding().factorInput;
        int hourOfDay = DateTime.now().getHourOfDay();
        float mealFactor = PreferenceStore.getInstance().getMealFactorForHour(hourOfDay);
        factorInput.setText(mealFactor >= 0 ? FloatUtils.parseFloat(mealFactor) : null);
        factorInput.setHint(getString(PreferenceStore.getInstance().getMealFactorUnit().titleResId));
    }

    private boolean inputIsValid() {
        boolean isValid = true;

        // Blood Sugar
        if (!Validator.validateEditTextEvent(getContext(), getBinding().bloodsugarCurrentInput.getEditText(), Category.BLOODSUGAR, false)) {
            isValid = false;
        }
        if (!Validator.validateEditTextEvent(getContext(), getBinding().bloodsugarTargetInput.getEditText(), Category.BLOODSUGAR, false)) {
            isValid = false;
        }
        if (!Validator.validateEditTextEvent(getContext(), getBinding().correctionInput.getEditText(), Category.BLOODSUGAR, false)) {
            isValid = false;
        }

        // Meal
        if (getBinding().foodInputView.getTotalCarbohydrates() > 0) {
            StickyHintInputView factorInput = getBinding().factorInput;
            // Factor
            if (!Validator.validateEditTextFactor(getContext(), factorInput.getEditText(), false)) {
                isValid = false;
            } else {
                factorInput.setError(null);
            }
        }

        return isValid;
    }

    private float getBloodSugar() {
        StickyHintInputView input = getBinding().bloodsugarCurrentInput;
        return PreferenceStore.getInstance().formatCustomToDefaultUnit(
            Category.BLOODSUGAR,
            FloatUtils.parseNumber(input.getText()));
    }

    private float getTargetBloodSugar() {
        StickyHintInputView input = getBinding().bloodsugarTargetInput;
        return Validator.containsNumber(input.getText()) ?
            PreferenceStore.getInstance().formatCustomToDefaultUnit(
                Category.BLOODSUGAR,
                FloatUtils.parseNumber(input.getText())) :
            PreferenceStore.getInstance().getTargetValue();
    }

    private float getCorrectionFactor() {
        StickyHintInputView input = getBinding().correctionInput;
        int hourOfDay = DateTime.now().getHourOfDay();
        return Validator.containsNumber(input.getText()) ?
            PreferenceStore.getInstance().formatCustomToDefaultUnit(
                Category.BLOODSUGAR,
                FloatUtils.parseNumber(input.getText())) :
            PreferenceStore.getInstance().getCorrectionFactorForHour(hourOfDay);
    }

    private float getCarbohydrates() {
        return getBinding().foodInputView.getTotalCarbohydrates();
    }

    private float getMealFactor() {
        StickyHintInputView input = getBinding().factorInput;
        return Validator.containsNumber(input.getText()) ?
            FloatUtils.parseNumber(input.getText()) :
            FloatUtils.parseNumber(input.getHint());
    }

    private void calculate() {
        if (inputIsValid()) {

            float bloodSugar = getBloodSugar();
            float targetBloodSugar = getTargetBloodSugar();
            float correctionFactor = getCorrectionFactor();
            float carbohydrates = getCarbohydrates();
            float mealFactor = getMealFactor();
            MealFactorUnit mealFactorUnit = PreferenceStore.getInstance().getMealFactorUnit();

            Bolus bolus = Bolus.calculate(
                bloodSugar,
                targetBloodSugar,
                correctionFactor,
                carbohydrates,
                mealFactor,
                mealFactorUnit
            );
            if (bolus.isNeeded() && !PreferenceStore.getInstance().validateEventValue(Category.INSULIN, bolus.getTotal())) {
                boolean isCausedByMeal = bolus.getMeal() > bolus.getCorrection();
                StickyHintInputView cause = isCausedByMeal ? getBinding().factorInput : getBinding().correctionInput;
                cause.setError(getString(R.string.validator_value_unrealistic));
                return;
            }

            StringBuilder builderFormula = new StringBuilder();
            StringBuilder builderFormulaContent = new StringBuilder();

            if (bolus.getMeal() > 0) {
                // The factor applies to units, so gram must be converted first for a comprehensible formula
                String mealAcronym = PreferenceStore.getInstance().getUnitAcronym(Category.MEAL);
                String unitAcronym = getResources().getStringArray(R.array.meal_units_acronyms)[mealFactorUnit.index + 1];
                String units = FloatUtils.parseFloat(carbohydrates * mealFactorUnit.factor);
                if (!unitAcronym.equals(mealAcronym)) {
                    builderFormulaContent.append(String.format("%s %s = %s %s\n",
                        PreferenceStore.getInstance().getMeasurementForUi(Category.MEAL, carbohydrates),
                        mealAcronym,
                        units,
                        unitAcronym));
                }

                builderFormula.append(String.format("%s × %s + ",
                    unitAcronym,
                    getString(mealFactorUnit.titleResId)));
                builderFormulaContent.append(String.format("%s %s × %s + ",
                    units,
                    unitAcronym,
                    FloatUtils.parseFloat(mealFactor)));
            }

            builderFormula.append(String.format("(%s - %s) / %s",
                getString(R.string.bloodsugar),
                getString(R.string.pref_therapy_targets_target),
                getString(R.string.correction_value)));

            String bloodSugarUnit = PreferenceStore.getInstance().getUnitAcronym(Category.BLOODSUGAR);
            builderFormulaContent.append(String.format("(%s %s - %s %s) / %s %s",
                PreferenceStore.getInstance().getMeasurementForUi(Category.BLOODSUGAR, bloodSugar), bloodSugarUnit,
                PreferenceStore.getInstance().getMeasurementForUi(Category.BLOODSUGAR, targetBloodSugar), bloodSugarUnit,
                PreferenceStore.getInstance().getMeasurementForUi(Category.BLOODSUGAR, correctionFactor), bloodSugarUnit));

            builderFormula.append(String.format(" = %s", getString(R.string.bolus)));
            builderFormulaContent.append(String.format(" = %s %s",
                FloatUtils.parseFloat(bolus.getTotal()),
                PreferenceStore.getInstance().getUnitAcronym(Category.INSULIN)));

            showResult(builderFormula.toString(), builderFormulaContent.toString(), bloodSugar, carbohydrates, bolus);
        }
    }

    // Values are normalized
    private void showResult(String formula, String formulaContent, float bloodSugar, float carbohydrates, Bolus bolus) {
        float insulin = bolus.getTotal();
        boolean isLow = Bolus.isLow(bloodSugar, PreferenceStore.getInstance().getLimitHypoglycemia());

        // Build AlertDialog
        MaterialAlertDialogBuilder dialogBuilder = new MaterialAlertDialogBuilder(getContext());
        LayoutInflater inflater = LayoutInflater.from(getContext());
        final View viewPopup = inflater.inflate(R.layout.dialog_calculator_result, null);

        final ViewGroup infoLayout = viewPopup.findViewById(R.id.dialog_calculator_result_info);

        TextView textViewFormula = viewPopup.findViewById(R.id.dialog_calculator_result_formula);
        textViewFormula.setText(formula);

        TextView textViewFormulaContent = viewPopup.findViewById(R.id.dialog_calculator_result_formula_content);
        textViewFormulaContent.setText(formulaContent);

        List<String> advices = new ArrayList<>();
        if (!bolus.isNeeded()) {
            advices.add(getString(R.string.bolus_no1));
        }
        if (isLow) {
            advices.add(getString(R.string.bolus_low));
        } else if (insulin < -1) {
            advices.add(getString(R.string.bolus_no2));
        }
        TextView textViewInfo = viewPopup.findViewById(R.id.textViewInfo);
        textViewInfo.setText(TextUtils.join(" ", advices));
        textViewInfo.setVisibility(advices.isEmpty() ? View.GONE : View.VISIBLE);
        viewPopup.findViewById(R.id.result).setVisibility(bolus.isNeeded() ? View.VISIBLE : View.GONE);

        TextView textViewValue = viewPopup.findViewById(R.id.textViewResult);
        textViewValue.setText(FloatUtils.parseFloat(insulin));

        TextView textViewUnit = viewPopup.findViewById(R.id.textViewUnit);
        textViewUnit.setText(PreferenceStore.getInstance().getUnitAcronym(Category.INSULIN));

        dialogBuilder.setView(viewPopup)
            .setTitle(R.string.bolus)
            .setNegativeButton(R.string.info, (dialog, id) -> { /* Set down below */ })
            .setPositiveButton(R.string.store_values, (dialog, id) -> storeValues(bloodSugar, carbohydrates, bolus))
            .setNeutralButton(R.string.back, (dialog, id) -> dialog.cancel());

        AlertDialog dialog = dialogBuilder.create();
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(view -> {
            infoLayout.setVisibility(View.VISIBLE);
            view.setEnabled(false);
        });
    }

    private void storeValues(float mgDl, float carbohydrates, Bolus bolus) {
        DateTime now = DateTime.now();
        Entry entry = new Entry();
        entry.setDate(now);
        EntryDao.getInstance().createOrUpdate(entry);

        BloodSugar bloodSugar = new BloodSugar();
        bloodSugar.setMgDl(mgDl);
        bloodSugar.setEntry(entry);
        MeasurementDao.getInstance(BloodSugar.class).createOrUpdate(bloodSugar);

        List<FoodEaten> foodEatenList = new ArrayList<>();
        if (carbohydrates > 0) {
            FoodInputView foodInputView = getBinding().foodInputView;
            foodEatenList.addAll(foodInputView.getFoodEatenList());
            meal.setCarbohydrates(foodInputView.getInputCarbohydrates());
            meal.setEntry(entry);
            MeasurementDao.getInstance(Meal.class).createOrUpdate(meal);

            for (FoodEaten foodEaten : foodEatenList) {
                if (foodEaten.getAmountInGrams() > 0) {
                    foodEaten.setMeal(meal);
                    FoodEatenDao.getInstance().createOrUpdate(foodEaten);
                }
            }
        }

        if (bolus.isNeeded()) {
            Insulin insulin = new Insulin();
            insulin.setBolus(bolus.getMeal());
            insulin.setCorrection(bolus.getCorrection());
            insulin.setEntry(entry);
            MeasurementDao.getInstance(Insulin.class).createOrUpdate(insulin);
        }

        Events.post(new EntryAddedEvent(entry, null, foodEatenList));

        openEntry(entry);
        clearInput();
        update();
    }

    private void openEntry(Entry entry) {
        openFragment(EntryEditFragment.newInstance(entry), true);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(FoodSearchEvent event) {
        openFragment(FoodSearchFragment.newInstance(true), true);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(BloodSugarPreferenceChangedEvent event) {
        updateTargetValue();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(FactorChangedEvent event) {
        updateMealFactor();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(MealFactorUnitChangedEvent event) {
        updateMealFactor();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(UnitChangedEvent event) {
        if (event.context == Category.BLOODSUGAR) {
            updateTargetValue();
            updateCorrectionValue();
        }
    }
}

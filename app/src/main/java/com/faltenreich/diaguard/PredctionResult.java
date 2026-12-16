package com.faltenreich.diaguard;

import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.faltenreich.diaguard.databinding.ActivityPredctionResultBinding;
import com.faltenreich.diaguard.databinding.ItemValueBinding;

/** Explains the estimation. It is neither a diagnosis nor a reason to feel safe, so it always leads to a next step. */
public class PredctionResult extends CareActivity<ActivityPredctionResultBinding> {

    @Override
    protected ActivityPredctionResultBinding createBinding(LayoutInflater inflater) {
        return ActivityPredctionResultBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityPredctionResultBinding binding = getBinding();
        boolean hasSigns = "1".equals(getIntent().getStringExtra("outcome"));
        (hasSigns ? Tone.WARNING : Tone.INFO).applyTo(binding.resultIcon,
            hasSigns ? R.drawable.care_ic_monitor_heart : R.drawable.care_ic_health_and_safety);
        binding.resultTitle.setText(hasSigns ? R.string.risk_result_signs : R.string.risk_result_no_signs);
        binding.resultText.setText(hasSigns ? R.string.risk_result_signs_text : R.string.risk_result_no_signs_text);

        addValue("glucose", R.string.risk_glucose, R.string.risk_unit_glucose, R.string.risk_glucose_details, RiskInsights::glucose);
        addValue("bloodPressure", R.string.risk_blood_pressure, R.string.risk_unit_pressure, R.string.risk_blood_pressure_details, RiskInsights::bloodPressure);
        addValue("bmi", R.string.risk_bmi, 0, R.string.risk_bmi_details, RiskInsights::bmi);
        addValue("insulin", R.string.risk_insulin, R.string.risk_unit_insulin, R.string.risk_insulin_help, null);
        addValue("skinThickness", R.string.risk_skin, R.string.risk_unit_skin, R.string.risk_skin_help, null);
        addValue("age", R.string.risk_age, R.string.risk_unit_years, R.string.risk_age_help, null);
        addValue("pregnancies", R.string.risk_pregnancies, 0, R.string.risk_pregnancies_help, null);
        addValue("diabetesPedigreeFunction", R.string.risk_pedigree, 0, R.string.risk_pedigree_help, null);

        binding.bookTest.setOnClickListener(view -> open(LabTestActivity.class));
        binding.askDoctor.setOnClickListener(view -> open(FindDoctorActivity.class));
        binding.again.setOnClickListener(view -> finish());
    }

    private interface Rating {
        RiskInsights.Level rate(float value);
    }

    private void addValue(String extra, @StringRes int label, @StringRes int unit, @StringRes int details, @Nullable Rating rating) {
        String value = getIntent().getStringExtra(extra);
        if (value == null) {
            return;
        }
        ItemValueBinding item = ItemValueBinding.inflate(getLayoutInflater(), getBinding().values, true);
        item.label.setText(label);
        item.value.setText(unit != 0 ? value + " " + getString(unit) : value);
        item.details.setText(details);
        if (rating != null) {
            showLevel(item, rating.rate(Float.parseFloat(value)));
        } else {
            item.level.setVisibility(View.GONE);
        }
        item.getRoot().setOnClickListener(view -> {
            TransitionManager.beginDelayedTransition(getBinding().scroll);
            item.details.setVisibility(item.details.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        });
    }

    private void showLevel(ItemValueBinding item, RiskInsights.Level level) {
        switch (level) {
            case LOW: Tone.WARNING.applyTo(item.level, getString(R.string.level_low)); break;
            case NORMAL: Tone.GOOD.applyTo(item.level, getString(R.string.level_normal)); break;
            case RAISED: Tone.WARNING.applyTo(item.level, getString(R.string.level_raised)); break;
            default: Tone.BAD.applyTo(item.level, getString(R.string.level_high));
        }
    }
}

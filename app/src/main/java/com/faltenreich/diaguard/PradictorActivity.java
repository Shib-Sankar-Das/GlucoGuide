package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.annotation.Nullable;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.faltenreich.diaguard.databinding.ActivityPradictorBinding;
import com.faltenreich.diaguard.databinding.SheetBmiBinding;
import com.faltenreich.diaguard.shared.security.InputValidator;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Collects the values for the estimation of the diabetes risk. */
public class PradictorActivity extends CareActivity<ActivityPradictorBinding> {

    // The free hosting plan of the service takes more than a minute to start after a break
    private static final int TIMEOUT_IN_MILLIS = 120_000;
    private static final String SERVICE = "https://diabetesprediction-84qe.onrender.com/";

    private static final class Field {

        final String parameter;
        final String extra;
        final float min;
        final float max;

        Field(String parameter, String extra, float min, float max) {
            this.parameter = parameter;
            this.extra = extra;
            this.min = min;
            this.max = max;
        }
    }

    private final Map<EditText, Field> fields = new LinkedHashMap<>();
    private RequestQueue requestQueue;

    @Override
    protected ActivityPradictorBinding createBinding(LayoutInflater inflater) {
        return ActivityPradictorBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityPradictorBinding binding = getBinding();
        // In the order of the screen
        fields.put(binding.age, new Field("Age", "age", 1, 120));
        fields.put(binding.pregnancies, new Field("Pregnancies", "pregnancies", 0, 20));
        fields.put(binding.bmi, new Field("BMI", "bmi", 10, 100));
        fields.put(binding.glucose, new Field("Glucose", "glucose", 20, 600));
        fields.put(binding.bloodPressure, new Field("BloodPressure", "bloodPressure", 20, 250));
        fields.put(binding.insulin, new Field("Insulin", "insulin", 1, 1000));
        fields.put(binding.skinThickness, new Field("SkinThickness", "skinThickness", 1, 110));
        fields.put(binding.pedigree, new Field("DiabetesPedigreeFunction", "diabetesPedigreeFunction", 0.01f, 3));
        for (EditText input : fields.keySet()) {
            Inputs.onChange(input, text -> {
                Inputs.setError(input, null);
                showProgress();
            });
            input.setOnFocusChangeListener((view, hasFocus) -> {
                if (!hasFocus && !Inputs.text(input).isEmpty()) {
                    validate(input);
                }
            });
        }
        binding.pedigree.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.calculateBmi.setOnClickListener(view -> showBmiCalculator());
        binding.check.setOnClickListener(view -> submit());
        showProgress();

        requestQueue = Volley.newRequestQueue(this);
        if (savedInstanceState == null) {
            // Starts the service while the values are being entered. Does not contain any data.
            requestQueue.add(createWakeUp());
        }
    }

    @Override
    protected void onDestroy() {
        if (requestQueue != null) {
            requestQueue.cancelAll(this);
        }
        super.onDestroy();
    }

    private Request<String> createWakeUp() {
        StringRequest request = new StringRequest(Request.Method.GET, SERVICE, response -> { }, error -> { });
        request.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_IN_MILLIS, 0, 1));
        request.setShouldCache(false);
        request.setTag(this);
        return request;
    }

    private void showProgress() {
        int count = 0;
        for (Map.Entry<EditText, Field> entry : fields.entrySet()) {
            count += parse(entry.getKey(), entry.getValue()) != null ? 1 : 0;
        }
        getBinding().progress.setProgressCompat(count, true);
        getBinding().progressText.setText(getString(R.string.risk_progress, count, fields.size()));
    }

    /** Accepts both decimal separators, since the keyboard does not always offer the one of the language. */
    @Nullable
    private static Float parse(EditText input, Field field) {
        return InputValidator.parseInRange(Inputs.text(input).replace(',', '.'), field.min, field.max);
    }

    private boolean validate(EditText input) {
        Field field = fields.get(input);
        boolean isValid = parse(input, field) != null;
        Inputs.setError(input, isValid ? null : getString(R.string.error_number_range, format(field.min), format(field.max)));
        return isValid;
    }

    private static String format(float value) {
        return value == (int) value ? String.valueOf((int) value) : String.valueOf(value);
    }

    private void submit() {
        EditText firstInvalid = null;
        for (EditText input : fields.keySet()) {
            if (!validate(input) && firstInvalid == null) {
                firstInvalid = input;
            }
        }
        if (firstInvalid != null) {
            Inputs.reject(firstInvalid, getString(R.string.error_number_range,
                format(fields.get(firstInvalid).min), format(fields.get(firstInvalid).max)));
            return;
        }
        Map<String, Object> parameters = new HashMap<>();
        Intent result = new Intent(this, PredctionResult.class);
        for (Map.Entry<EditText, Field> entry : fields.entrySet()) {
            String value = format(parse(entry.getKey(), entry.getValue()));
            parameters.put(entry.getValue().parameter, value);
            result.putExtra(entry.getValue().extra, value);
        }
        predict(new JSONObject(parameters), result);
    }

    private void predict(JSONObject parameters, Intent result) {
        showProgress(R.string.risk_running, getString(R.string.risk_running_text), () -> requestQueue.cancelAll(this));
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, SERVICE + "predict", parameters,
            response -> {
                hideProgress();
                String outcome = response.optString("Diabetic");
                if (outcome.equals("0") || outcome.equals("1")) {
                    startActivity(result.putExtra("outcome", outcome));
                } else {
                    showError();
                }
            },
            error -> {
                hideProgress();
                showError();
            });
        request.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_IN_MILLIS, 0, 1));
        request.setShouldCache(false);
        request.setTag(this);
        requestQueue.add(request);
    }

    private void showError() {
        showMessage(getString(R.string.risk_unavailable), R.string.try_again, this::submit);
    }

    private void showBmiCalculator() {
        SheetBmiBinding content = SheetBmiBinding.inflate(getLayoutInflater());
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        sheet.setContentView(content.getRoot());
        Runnable update = () -> {
            Float height = InputValidator.parseInRange(Inputs.text(content.height).replace(',', '.'), 50, 250);
            Float weight = InputValidator.parseInRange(Inputs.text(content.weight).replace(',', '.'), 10, 400);
            Float bmi = height != null && weight != null ? RiskInsights.bmi(height, weight) : null;
            boolean isValid = bmi != null && bmi >= 10 && bmi <= 100;
            content.result.setText(isValid ? format(Math.round(bmi * 10) / 10f) : getString(R.string.placeholder));
            content.apply.setEnabled(isValid);
        };
        Inputs.onChange(content.height, text -> update.run());
        Inputs.onChange(content.weight, text -> update.run());
        content.weight.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE && content.apply.isEnabled()) {
                content.apply.performClick();
                return true;
            }
            return false;
        });
        content.apply.setOnClickListener(view -> {
            getBinding().bmi.setText(content.result.getText());
            Inputs.setError(getBinding().bmi, null);
            sheet.dismiss();
        });
        sheet.setOnShowListener(dialog -> content.height.requestFocus(View.FOCUS_DOWN));
        sheet.show();
    }
}

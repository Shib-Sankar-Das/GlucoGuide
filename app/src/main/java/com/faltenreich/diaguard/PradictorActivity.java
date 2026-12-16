package com.faltenreich.diaguard;

import android.app.Dialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.faltenreich.diaguard.shared.security.InputValidator;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class PradictorActivity extends AppCompatActivity {

    private EditText pregnancies, skinThickness, dpf, glucose, insulin, age, bloodPressure, bmi;
    private View predictB;
    private String pregnanciesStr, skinThicknessStr, dpfStr, glucoseStr, insulinStr, ageStr, bloodPressureStr, bmiStr;
    // The free hosting plan of the service takes more than a minute to start after a break
    private static final int TIMEOUT_IN_MILLIS = 120_000;
    private static final String URL = "https://diabetesprediction-84qe.onrender.com/predict";
    private Dialog progressDialog;
    private RequestQueue requestQueue;
    private TextView dialogText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pradictor);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        pregnancies = findViewById(R.id.pregnancies);
        skinThickness = findViewById(R.id.SkinThickness);
        dpf = findViewById(R.id.DPF);
        glucose = findViewById(R.id.Glucose);
        insulin = findViewById(R.id.Insulin);
        age = findViewById(R.id.age);
        bloodPressure = findViewById(R.id.BloodPressure);
        bmi = findViewById(R.id.bmi);

        predictB = findViewById(R.id.predictB);

        progressDialog = new Dialog(PradictorActivity.this);
        progressDialog.setContentView(R.layout.dialog_progress);
        progressDialog.setCanceledOnTouchOutside(false);
        progressDialog.setOnCancelListener(dialog -> requestQueue.cancelAll(this));
        progressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        dialogText = progressDialog.findViewById(R.id.dialog_text);
        dialogText.setText("Predicting...\nThis can take up to two minutes");

        requestQueue = Volley.newRequestQueue(this);

        predictB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (validateData()) {
                    predict();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        requestQueue.cancelAll(this);
        progressDialog.dismiss();
        super.onDestroy();
    }

    private boolean validateData() {
        pregnanciesStr = read(pregnancies, 0, 20);
        skinThicknessStr = read(skinThickness, 1, 110);
        dpfStr = read(dpf, 0.01f, 3);
        glucoseStr = read(glucose, 20, 600);
        insulinStr = read(insulin, 1, 1000);
        ageStr = read(age, 1, 120);
        bloodPressureStr = read(bloodPressure, 20, 250);
        bmiStr = read(bmi, 10, 100);

        return pregnanciesStr != null && skinThicknessStr != null && dpfStr != null && glucoseStr != null
                && insulinStr != null && ageStr != null && bloodPressureStr != null && bmiStr != null;
    }

    /** Returns the entered number, or null after marking an input that is not a plausible value. */
    private static String read(EditText input, float min, float max) {
        Float value = InputValidator.parseInRange(input.getText().toString(), min, max);
        if (value == null) {
            input.setError("Enter a number between " + format(min) + " and " + format(max));
            return null;
        }
        return format(value);
    }

    private static String format(float value) {
        return value == (int) value ? String.valueOf((int) value) : String.valueOf(value);
    }

    private void predict() {
        progressDialog.show();

        Map<String, Object> params = new HashMap<>();
        params.put("Pregnancies", pregnanciesStr);
        params.put("Glucose", glucoseStr);
        params.put("BloodPressure", bloodPressureStr);
        params.put("SkinThickness", skinThicknessStr);
        params.put("Insulin", insulinStr);
        params.put("BMI", bmiStr);
        params.put("DiabetesPedigreeFunction", dpfStr);
        params.put("Age", ageStr);

        JSONObject jsonParams = new JSONObject(params);

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.POST, URL, jsonParams,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        progressDialog.dismiss();
                        String outcome = response.optString("Diabetic");
                        if (!outcome.equals("0") && !outcome.equals("1")) {
                            showError();
                            return;
                        }

                        Intent intent = new Intent(PradictorActivity.this, PredctionResult.class);
                        intent.putExtra("outcome", outcome);
                        intent.putExtra("age", ageStr);
                        intent.putExtra("bmi", bmiStr);
                        intent.putExtra("bloodPressure", bloodPressureStr);
                        intent.putExtra("diabetesPedigreeFunction", dpfStr);
                        intent.putExtra("glucose", glucoseStr);
                        intent.putExtra("insulin", insulinStr);
                        intent.putExtra("pregnancies", pregnanciesStr);
                        intent.putExtra("skinThickness", skinThicknessStr);

                        startActivity(intent);
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError volleyError) {
                        progressDialog.dismiss();
                        showError();
                    }
                }) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        jsonObjectRequest.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_IN_MILLIS, 0, 1));
        jsonObjectRequest.setTag(this);
        requestQueue.add(jsonObjectRequest);
    }

    private void showError() {
        Toast.makeText(this, "The prediction is currently unavailable. Please try again later.", Toast.LENGTH_LONG).show();
    }
}

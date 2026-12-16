package com.faltenreich.diaguard;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class FoodScannetActivity extends AppCompatActivity {
    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int CAMERA_PERMISSION_CODE = 100;
    private static final long MAX_RESPONSE_BYTES = 1024 * 1024;

    private final OkHttpClient client = new OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build();
    private TextView resultTextView;
    private ImageView capturedImageView;
    private Button captureButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_scannet); // Ensure this is the correct layout file

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        resultTextView = findViewById(R.id.resultTextView);
        capturedImageView = findViewById(R.id.capturedImageView);
        captureButton = findViewById(R.id.captureButton);
        captureButton.setOnClickListener(v -> {
            if (BuildConfig.FOOD_SCAN_URL.isEmpty()) {
                showResult("The food scanner is not available in this version of the app.");
            } else {
                checkCameraPermission();
            }
        });
    }

    @Override
    protected void onDestroy() {
        client.dispatcher().cancelAll();
        super.onDestroy();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            dispatchTakePictureIntent();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                dispatchTakePictureIntent();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            if (data != null && data.getExtras() != null) {
                Bitmap imageBitmap = (Bitmap) data.getExtras().get("data");
                if (imageBitmap != null) {
                    capturedImageView.setImageBitmap(imageBitmap);
                    capturedImageView.setVisibility(View.VISIBLE);
                    sendImageToApi(imageBitmap);
                } else {
                    Toast.makeText(this, "Failed to capture image", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "No image data found", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** The image is sent to our own service, which holds the key for the image recognition (see server/food-scan). */
    private void sendImageToApi(Bitmap imageBitmap) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Session.openLogin(this, null);
            return;
        }
        captureButton.setEnabled(false);
        showResult("Analyzing...");

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        imageBitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream);
        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image", "food.jpg",
                        RequestBody.create(stream.toByteArray(), MediaType.parse("image/jpeg")))
                .build();

        user.getIdToken(false)
                .addOnSuccessListener(this, token -> client.newCall(new Request.Builder()
                        .url(BuildConfig.FOOD_SCAN_URL)
                        .header("Authorization", "Bearer " + token.getToken())
                        .post(requestBody)
                        .build()
                ).enqueue(new Callback() {
                    @Override
                    public void onFailure(@NonNull Call call, @NonNull IOException e) {
                        onResult("The image could not be analyzed. Please check your connection and try again.");
                    }

                    @Override
                    public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                        try (response) {
                            if (response.code() == 429) {
                                onResult("Too many scans. Please wait a minute and try again.");
                            } else if (response.isSuccessful()) {
                                onResult(describe(new JSONObject(response.peekBody(MAX_RESPONSE_BYTES).string())));
                            } else {
                                onResult("The image could not be analyzed. Please try again later.");
                            }
                        } catch (JSONException e) {
                            onResult("No food found in this image.");
                        }
                    }
                }))
                .addOnFailureListener(this, e ->
                        onResult("The image could not be analyzed. Please check your connection and try again."));
    }

    private void onResult(String text) {
        runOnUiThread(() -> {
            captureButton.setEnabled(true);
            showResult(text);
        });
    }

    private void showResult(String text) {
        resultTextView.setText(text);
    }

    /** Describes the most likely food. Throws if the response does not contain any. */
    private static String describe(JSONObject response) throws JSONException {
        JSONObject food = response.getJSONArray("items").getJSONObject(0).getJSONArray("food").getJSONObject(0);
        JSONObject info = food.getJSONObject("food_info");
        JSONObject nutrition = info.getJSONObject("nutrition");

        StringBuilder builder = new StringBuilder();
        append(builder, info.optString("display_name"));
        append(builder, "Glycemic Index: %.0f", nutrition, "glycemic_index");
        append(builder, "Carbs: %.1f g/100g", nutrition, "carbs_100g");
        append(builder, "Fibers: %.1f g/100g", nutrition, "fibers_100g");
        append(builder, "Sugars: %.1f g/100g", nutrition, "sugars_100g");
        append(builder, "Proteins: %.1f g/100g", nutrition, "proteins_100g");
        append(builder, "Fat: %.1f g/100g", nutrition, "fat_100g");
        append(builder, "G per serving: %.1f", info, "g_per_serving");
        append(builder, "Quantity: %.1f", food, "quantity");
        return builder.toString();
    }

    private static void append(StringBuilder builder, String format, JSONObject json, String key) {
        double value = json.optDouble(key);
        if (!Double.isNaN(value)) {
            append(builder, String.format(Locale.getDefault(), format, value));
        }
    }

    private static void append(StringBuilder builder, String line) {
        if (!line.isEmpty()) {
            builder.append(line).append('\n');
        }
    }
}

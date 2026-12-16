package com.faltenreich.diaguard;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.faltenreich.diaguard.shared.networking.HttpClient;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Optional online recognition of food, which also knows the nutrition values. The photo is sent to our own service,
 * which holds the key for the image recognition (see server/food-scan).
 */
final class FoodScanService {

    interface Listener {
        /** @param description Most likely food with its nutrition values, one per line */
        void onRecognized(String name, String description);

        void onFailed(@StringRes int message);
    }

    private static final long MAX_RESPONSE_BYTES = 1024 * 1024;

    private final OkHttpClient client = HttpClient.withTimeout(60);
    private final Handler handler = new Handler(Looper.getMainLooper());

    static boolean isAvailable() {
        return !BuildConfig.FOOD_SCAN_URL.isEmpty();
    }

    void cancel() {
        handler.removeCallbacksAndMessages(null);
        client.dispatcher().cancelAll();
    }

    void recognize(FirebaseUser user, Bitmap photo, Listener listener) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        photo.compress(Bitmap.CompressFormat.JPEG, 90, stream);
        RequestBody body = new MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", "food.jpg", RequestBody.create(stream.toByteArray(), MediaType.parse("image/jpeg")))
            .build();
        user.getIdToken(false)
            .addOnSuccessListener(token -> client.newCall(new Request.Builder()
                .url(BuildConfig.FOOD_SCAN_URL)
                .header("Authorization", "Bearer " + token.getToken())
                .post(body)
                .build()
            ).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException exception) {
                    fail(listener, R.string.photo_service_failed);
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    try (response) {
                        if (response.code() == 429) {
                            fail(listener, R.string.photo_service_limit);
                        } else if (!response.isSuccessful()) {
                            fail(listener, R.string.photo_service_failed);
                        } else {
                            read(new JSONObject(response.peekBody(MAX_RESPONSE_BYTES).string()), listener);
                        }
                    } catch (JSONException exception) {
                        fail(listener, R.string.photo_nothing_found);
                    }
                }
            }))
            .addOnFailureListener(exception -> fail(listener, R.string.photo_service_failed));
    }

    private void fail(Listener listener, @StringRes int message) {
        handler.post(() -> listener.onFailed(message));
    }

    /** Throws if the response does not contain any food. */
    private void read(JSONObject response, Listener listener) throws JSONException {
        JSONObject food = response.getJSONArray("items").getJSONObject(0).getJSONArray("food").getJSONObject(0);
        JSONObject info = food.getJSONObject("food_info");
        JSONObject nutrition = info.getJSONObject("nutrition");
        String name = info.optString("display_name");
        StringBuilder description = new StringBuilder(name);
        append(description, "Glycemic Index: %.0f", nutrition, "glycemic_index");
        append(description, "Carbs: %.1f g/100g", nutrition, "carbs_100g");
        append(description, "Fibers: %.1f g/100g", nutrition, "fibers_100g");
        append(description, "Sugars: %.1f g/100g", nutrition, "sugars_100g");
        append(description, "Proteins: %.1f g/100g", nutrition, "proteins_100g");
        append(description, "Fat: %.1f g/100g", nutrition, "fat_100g");
        append(description, "G per serving: %.1f", info, "g_per_serving");
        append(description, "Quantity: %.1f", food, "quantity");
        handler.post(() -> listener.onRecognized(name, description.toString()));
    }

    private static void append(StringBuilder builder, String format, @Nullable JSONObject json, String key) {
        double value = json != null ? json.optDouble(key) : Double.NaN;
        if (!Double.isNaN(value)) {
            builder.append('\n').append(String.format(Locale.getDefault(), format, value));
        }
    }
}

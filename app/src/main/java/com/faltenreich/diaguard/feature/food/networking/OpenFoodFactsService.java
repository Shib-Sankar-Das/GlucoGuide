package com.faltenreich.diaguard.feature.food.networking;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.faltenreich.diaguard.feature.food.networking.dto.ProductDto;
import com.faltenreich.diaguard.feature.food.networking.dto.ProductResponseDto;
import com.faltenreich.diaguard.feature.food.networking.dto.SearchResponseDto;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.async.DataCallback;
import com.faltenreich.diaguard.shared.networking.NetworkResponse;
import com.faltenreich.diaguard.shared.networking.NetworkService;

import java.net.HttpURLConnection;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OpenFoodFactsService extends NetworkService<OpenFoodFactsServer> {

    private static final String TAG = OpenFoodFactsService.class.getSimpleName();
    private static final int PAGE_SIZE = 50;
    private static final int JSON = 1;

    // Without this list, the api answers with everything it knows, which is too slow for the timeout
    private static final String FIELDS = "code,sortkey,lang,product_name,brands,ingredients_text,labels,nutriments,"
        + "last_edit_dates_tags,image_front_url,nutriscore_grade,serving_quantity";

    // The service is run by volunteers and sometimes refuses to answer when it is busy
    private static final int MAX_ATTEMPTS = 3;
    private static final int RETRY_DELAY_IN_MILLIS = 1_000;

    public interface ProductCallback {
        void onFound(ProductDto product);
        void onUnknown();
        void onError();
    }

    private static OpenFoodFactsService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());

    public static OpenFoodFactsService getInstance() {
        if (instance == null) {
            instance = new OpenFoodFactsService();
        }
        return instance;
    }

    private OpenFoodFactsService() {
        super(new OpenFoodFactsServer());
    }

    /** The result is null if the service does not respond, even after some attempts. */
    public void search(String query, int page, DataCallback<SearchResponseDto> callback) {
        // Other characters are operators of the search service
        search(query != null ? query.replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").trim() : "", page, 1, callback);
    }

    private void search(String query, int page, int attempt, DataCallback<SearchResponseDto> callback) {
        // Every second attempt goes to the predecessor
        execute(attempt % 2 == 1 ? search(query, page) : searchLegacy(query, page), new NetworkResponseListener<SearchResponseDto>() {
            @Override
            public void onResponse(NetworkResponse<SearchResponseDto> response) {
                if (response.getData() != null) {
                    callback.onResult(response.getData());
                } else {
                    onError(response);
                }
            }

            @Override
            public void onError(NetworkResponse<SearchResponseDto> response) {
                if (attempt < MAX_ATTEMPTS) {
                    handler.postDelayed(() -> search(query, page, attempt + 1, callback), RETRY_DELAY_IN_MILLIS);
                } else {
                    callback.onResult(null);
                }
            }
        });
    }

    // Both start with page 1
    private Call<SearchResponseDto> search(String query, int page) {
        return server.api.search(query, Helper.getLanguageCode(), page + 1, PAGE_SIZE, FIELDS);
    }

    private Call<SearchResponseDto> searchLegacy(String query, int page) {
        return server.api.searchLegacy(query, page + 1, PAGE_SIZE, Helper.getCountryCode(), Helper.getLanguageCode(), JSON, FIELDS);
    }

    /** @param barcode Digits only, see Barcode.isProduct() */
    public void getProduct(String barcode, ProductCallback callback) {
        server.api.getProduct(barcode, Helper.getLanguageCode(), FIELDS).enqueue(new Callback<ProductResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<ProductResponseDto> call, @NonNull Response<ProductResponseDto> response) {
                ProductResponseDto body = response.body();
                if (body != null && body.product != null) {
                    callback.onFound(body.product);
                } else if (body != null || response.code() == HttpURLConnection.HTTP_NOT_FOUND) {
                    callback.onUnknown();
                } else {
                    callback.onError();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductResponseDto> call, @NonNull Throwable throwable) {
                callback.onError();
            }
        });
    }
}

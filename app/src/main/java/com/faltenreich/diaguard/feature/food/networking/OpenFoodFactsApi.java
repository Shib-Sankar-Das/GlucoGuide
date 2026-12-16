package com.faltenreich.diaguard.feature.food.networking;

import com.faltenreich.diaguard.feature.food.networking.dto.ProductResponseDto;
import com.faltenreich.diaguard.feature.food.networking.dto.SearchResponseDto;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

interface OpenFoodFactsApi {

    @GET("https://search.openfoodfacts.org/search")
    Call<SearchResponseDto> search(
        @Query("q") String query,
        @Query("langs") String languageCode,
        @Query("page") int page,
        @Query("page_size") int pageSize,
        @Query("fields") String fields
    );

    /** Predecessor of the search service. It is often busy, but independent of it. */
    @GET("/cgi/search.pl")
    Call<SearchResponseDto> searchLegacy(
        @Query("search_terms") String query,
        @Query("page") int page,
        @Query("page_size") int pageSize,
        @Query("cc") String countryCode,
        @Query("lc") String languageCode,
        @Query("json") int isJson,
        @Query("fields") String fields
    );

    @GET("/api/v2/product/{barcode}")
    Call<ProductResponseDto> getProduct(
        @Path("barcode") String barcode,
        @Query("lc") String languageCode,
        @Query("fields") String fields
    );
}

package com.faltenreich.diaguard.shared.networking;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

abstract public class NetworkServer<API> {

    public final API api;

    public NetworkServer(Class<API> clazz) {
        this.api = new Retrofit.Builder()
                .client(HttpClient.withTimeout(30))
                .baseUrl(getBaseUrl())
                .addConverterFactory(GsonConverterFactory.create(createGson()))
                .build()
                .create(clazz);
    }

    /** Public services are not strict about their types, and a single product must not break the whole answer. */
    private static Gson createGson() {
        return new GsonBuilder()
            .registerTypeAdapter(Float.class, new NetworkTypeFloatAdapter())
            .registerTypeAdapter(String.class, new NetworkTypeStringAdapter())
            .create();
    }

    public abstract String getBaseUrl();
}

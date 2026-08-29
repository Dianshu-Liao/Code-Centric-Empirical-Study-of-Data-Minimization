package com.example.tokenapp.network;

import com.example.tokenapp.data.TokenStorage;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Builds and exposes a configured {@link ApiService}. The OkHttp client is
 * wired with an {@link AuthInterceptor} that injects the stored Bearer token.
 */
public class ApiClient {

    // Replace with your real remote service base URL. Must end with '/'.
    private static final String BASE_URL = "https://api.example.com/v1/";

    private ApiClient() {
        // no instances
    }

    public static ApiService create(TokenStorage tokenStorage) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokenStorage))
                .addInterceptor(logging)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        return retrofit.create(ApiService.class);
    }
}

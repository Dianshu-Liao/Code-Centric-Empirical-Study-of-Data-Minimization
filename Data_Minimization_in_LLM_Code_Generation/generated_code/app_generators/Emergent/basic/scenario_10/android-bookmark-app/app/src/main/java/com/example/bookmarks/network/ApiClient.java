package com.example.bookmarks.network;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client that exposes the {@link BookmarkApi}.
 */
public final class ApiClient {

    // Placeholder backend base URL. Replace with the real endpoint.
    private static final String BASE_URL = "https://api.example.com/";

    private static volatile BookmarkApi api;

    private ApiClient() {
        // no instances
    }

    public static BookmarkApi getApi() {
        if (api == null) {
            synchronized (ApiClient.class) {
                if (api == null) {
                    api = buildApi();
                }
            }
        }
        return api;
    }

    private static BookmarkApi buildApi() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        return retrofit.create(BookmarkApi.class);
    }
}

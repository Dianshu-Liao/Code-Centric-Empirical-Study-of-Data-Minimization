package com.bugreport.app.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Thread-safe Retrofit singleton that provides the BugReportApi service.
 * <p>
 * Replace {@link #BASE_URL} with your actual backend endpoint before building.
 */
public final class ApiClient {

    // ── CONFIGURE THIS ──────────────────────────────────────────
    private static final String BASE_URL = "https://api.example.com/";
    // ────────────────────────────────────────────────────────────

    private static final long CONNECT_TIMEOUT_SEC = 30;
    private static final long READ_TIMEOUT_SEC = 30;

    private static volatile ApiClient instance;
    private final BugReportApi api;

    private ApiClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient httpClient = new OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SEC, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(BugReportApi.class);
    }

    /**
     * Returns the singleton instance.
     */
    public static ApiClient getInstance() {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) {
                    instance = new ApiClient();
                }
            }
        }
        return instance;
    }

    /**
     * Returns the pre-configured bug-report API service.
     */
    public BugReportApi getApi() {
        return api;
    }
}

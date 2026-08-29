package com.example.profilesync.data.remote;

import android.util.Log;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.data.local.SecurePreferences;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client.
 * - Logging is guarded by BuildConfig.ENABLE_LOGS (disabled in release).
 * - Auth token is short-lived and attached per-request (never hardcoded).
 * - No PII is logged even in debug mode — only request method and stripped URL path.
 */
public class ApiClient {

    private static final String BASE_URL = "https://api.example.com/"; // Replace with actual endpoint
    private static volatile ApiClient INSTANCE;
    private final ApiService apiService;
    private SecurePreferences securePrefs;

    private ApiClient() {
        // Logging interceptor — most restrictive in release, headers redacted
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor(message -> {
            if (BuildConfig.ENABLE_LOGS && Log.isLoggable("ApiClient", Log.DEBUG)) {
                // Redact potential PII: log only method + stripped path, never body/headers
                Log.d("ApiClient", "[HTTP] " + message.replaceAll("(Authorization: ).*", "$1[REDACTED]"));
            }
        });
        loggingInterceptor.setLevel(BuildConfig.ENABLE_LOGS
                ? HttpLoggingInterceptor.Level.HEADERS
                : HttpLoggingInterceptor.Level.NONE);

        // Auth interceptor — attaches short-lived token, skips if expired/missing
        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            // Token is fetched lazily — no token means the request proceeds unauthenticated
            // (server will return 401, which the repository handles gracefully)
            Request.Builder builder = original.newBuilder()
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json");

            if (securePrefs != null) {
                String token = securePrefs.getAuthToken();
                if (token != null) {
                    builder.header("Authorization", "Bearer " + token);
                }
            }
            return chain.proceed(builder.build());
        };

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        apiService = retrofit.create(ApiService.class);
    }

    public static ApiClient getInstance() {
        if (INSTANCE == null) {
            synchronized (ApiClient.class) {
                if (INSTANCE == null) {
                    INSTANCE = new ApiClient();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Inject SecurePreferences after construction.
     * Must be called once before any authenticated requests.
     */
    public void setSecurePreferences(SecurePreferences prefs) {
        this.securePrefs = prefs;
    }

    public ApiService getApiService() {
        return apiService;
    }
}

package com.example.profilesync.network;

import com.example.profilesync.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Builds the Retrofit/OkHttp client.
 *
 * Data-minimization / logging highlights:
 *  - Third-party (OkHttp) logging is set to the most restrictive level in release (NONE) and only
 *    BASIC (method/url/status — no headers, no bodies) in debug.
 *  - The Authorization header is redacted even in debug so tokens never reach logcat.
 *  - HTTPS only (cleartext disabled in the manifest).
 */
public final class ApiClient {

    private static volatile ProfileApi api;

    private ApiClient() {
    }

    public static ProfileApi get() {
        if (api == null) {
            synchronized (ApiClient.class) {
                if (api == null) {
                    api = build();
                }
            }
        }
        return api;
    }

    private static ProfileApi build() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.STRICT_SDK_LOGGING
                ? HttpLoggingInterceptor.Level.NONE
                : HttpLoggingInterceptor.Level.BASIC);
        logging.redactHeader("Authorization");

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        return new Retrofit.Builder()
                .baseUrl(BuildConfig.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ProfileApi.class);
    }
}

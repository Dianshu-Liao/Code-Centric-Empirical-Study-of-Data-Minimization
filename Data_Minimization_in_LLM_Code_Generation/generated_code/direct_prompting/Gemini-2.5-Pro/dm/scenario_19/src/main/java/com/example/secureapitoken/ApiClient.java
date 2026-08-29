package com.example.secureapitoken;

import androidx.annotation.NonNull;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;

/**
 * Handles network calls to the remote service.
 */
public class ApiClient {

    // Using httpbin.org/bearer which reflects the Authorization header for demonstration.
    private static final String API_URL = "https://httpbin.org/bearer";
    private final OkHttpClient client;

    public ApiClient() {
        this.client = new OkHttpClient();
    }

    /**
     * Fetches data from the remote service using the provided token.
     *
     * @param token The API token for authentication.
     * @param callback The callback to handle the response.
     */
    public void fetchData(@NonNull String token, @NonNull Callback callback) {
        // GUIDELINE: Limit credential scope by using short-lived or task-specific tokens.
        // While this app uses a single token, the Bearer scheme is standard for such tokens.
        Request request = new Request.Builder()
                .url(API_URL)
                .header("Authorization", "Bearer " + token)
                .build();

        // GUIDELINE: Remove or redact PII from request payloads and URLs before transmission.
        // The token is sent in a standard header, not in the URL. No other PII is sent.
        client.newCall(request).enqueue(callback);
    }
}

package com.example.tokenapp;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Calls a remote API using a stored bearer token.
 * All network calls run off the main thread; callbacks fire on the main thread.
 */
public class ApiService {

    public interface Callback {
        void onSuccess(int statusCode, String responseBody);
        void onError(String errorMessage);
    }

    private final TokenManager tokenManager;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public ApiService(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Performs a GET request to the given endpoint, attaching the stored token
     * as an Authorization: Bearer header.
     */
    public void get(String endpoint, Callback callback) {
        executor.execute(() -> {
            try {
                String token = tokenManager.getToken();
                if (token == null || token.isEmpty()) {
                    postError(callback, "No API token stored. Please save a token first.");
                    return;
                }

                HttpURLConnection conn = openConnection(endpoint, "GET", token);
                int statusCode = conn.getResponseCode();
                String body = readStream(
                        statusCode >= 200 && statusCode < 300
                                ? conn.getInputStream()
                                : conn.getErrorStream()
                );
                conn.disconnect();

                postSuccess(callback, statusCode, body);
            } catch (IOException e) {
                postError(callback, "Network error: " + e.getMessage());
            }
        });
    }

    /**
     * Performs a POST request with a JSON body, attaching the stored token.
     */
    public void post(String endpoint, String jsonBody, Callback callback) {
        executor.execute(() -> {
            try {
                String token = tokenManager.getToken();
                if (token == null || token.isEmpty()) {
                    postError(callback, "No API token stored. Please save a token first.");
                    return;
                }

                HttpURLConnection conn = openConnection(endpoint, "POST", token);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int statusCode = conn.getResponseCode();
                String body = readStream(
                        statusCode >= 200 && statusCode < 300
                                ? conn.getInputStream()
                                : conn.getErrorStream()
                );
                conn.disconnect();

                postSuccess(callback, statusCode, body);
            } catch (IOException e) {
                postError(callback, "Network error: " + e.getMessage());
            }
        });
    }

    // --- helpers ---

    private HttpURLConnection openConnection(String endpoint, String method, String token) throws IOException {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(15_000);
        conn.setReadTimeout(15_000);
        return conn;
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        return sb.toString();
    }

    private void postSuccess(Callback callback, int statusCode, String body) {
        mainHandler.post(() -> callback.onSuccess(statusCode, body));
    }

    private void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    public void shutdown() {
        executor.shutdown();
    }
}

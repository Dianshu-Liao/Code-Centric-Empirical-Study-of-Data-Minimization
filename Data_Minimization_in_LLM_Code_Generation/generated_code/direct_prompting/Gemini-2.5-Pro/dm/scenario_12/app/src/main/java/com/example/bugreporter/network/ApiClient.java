package com.example.bugreporter.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.bugreporter.BuildConfig;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {

    // Use a single-thread executor to handle requests sequentially.
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    // Placeholder URL. In a real app, this would be a configurable endpoint.
    private static final String API_URL = "https://api.example.com/v1/bugs";

    public interface ApiCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public static void submitReport(String jsonPayload, ApiCallback callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Accept", "application/json");
                // Use short-lived timeouts to avoid long waits on poor networks.
                connection.setConnectTimeout(5000); // 5 seconds
                connection.setReadTimeout(10000); // 10 seconds
                connection.setDoOutput(true);

                try (OutputStream os = connection.getOutputStream()) {
                    byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = connection.getResponseCode();

                // Check for a successful response (e.g., 200 OK, 201 Created).
                if (responseCode >= 200 && responseCode < 300) {
                    mainThreadHandler.post(callback::onSuccess);
                } else {
                    // Avoid logging raw payloads or sensitive URLs in production.
                    if (BuildConfig.DEBUG) {
                        Log.w("ApiClient", "Server returned non-OK status: " + responseCode);
                    }
                    mainThreadHandler.post(() -> callback.onFailure(new Exception("Server error: " + responseCode)));
                }

            } catch (Exception e) {
                mainThreadHandler.post(() -> callback.onFailure(e));
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }
}

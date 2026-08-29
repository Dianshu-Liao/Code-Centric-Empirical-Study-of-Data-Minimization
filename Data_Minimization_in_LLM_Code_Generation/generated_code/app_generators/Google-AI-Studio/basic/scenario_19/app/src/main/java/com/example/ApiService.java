package com.example;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiService {

    public interface ApiCallback {
        void onResponse(ApiResponse response);
    }

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void executeGetRequest(String urlString, String apiToken, ApiCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(urlString);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                if (apiToken != null && !apiToken.trim().isEmpty()) {
                    String authHeader = apiToken.startsWith("Bearer ") ? apiToken : "Bearer " + apiToken;
                    connection.setRequestProperty("Authorization", authHeader);
                }

                connection.setRequestProperty("Accept", "application/json");

                int statusCode = connection.getResponseCode();
                boolean isSuccess = statusCode >= 200 && statusCode < 300;

                InputStream inputStream = isSuccess ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseBuilder = new StringBuilder();

                if (inputStream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        responseBuilder.append(line).append("\n");
                    }
                    reader.close();
                }

                ApiResponse response = new ApiResponse(
                        isSuccess,
                        statusCode,
                        responseBuilder.toString().trim(),
                        isSuccess ? null : "HTTP Error Code: " + statusCode
                );

                mainHandler.post(() -> callback.onResponse(response));

            } catch (Exception e) {
                ApiResponse errorResponse = new ApiResponse(
                        false,
                        -1,
                        null,
                        e.getMessage() != null ? e.getMessage() : "Unknown Network Error"
                );
                mainHandler.post(() -> callback.onResponse(errorResponse));
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }
}

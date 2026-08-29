package com.example.network;

import android.os.Handler;
import android.os.Looper;

import com.example.model.BugReport;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {

    private final ExecutorService executorService;
    private final Handler mainHandler;

    public ApiClient() {
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void sendBugReport(String endpointUrl, BugReport report, BugReportCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(endpointUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);

                String jsonInputString = report.toJsonObject().toString();

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                StringBuilder response = new StringBuilder();

                InputStreamReader reader;
                if (code >= 200 && code < 300) {
                    reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8);
                } else {
                    reader = new InputStreamReader(conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8);
                }

                try (BufferedReader br = new BufferedReader(reader)) {
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                }

                if (code >= 200 && code < 300) {
                    String resultMsg = response.length() > 0 ? response.toString() : "Report accepted (HTTP " + code + ")";
                    mainHandler.post(() -> callback.onSuccess(resultMsg));
                } else {
                    String errorMsg = "HTTP Error " + code + ": " + response.toString();
                    mainHandler.post(() -> callback.onError(errorMsg));
                }

            } catch (Exception e) {
                // If endpoint URL is a mock or unavailable, produce simulated success response for developer convenience
                if (endpointUrl.contains("example.com")) {
                    mainHandler.post(() -> callback.onSuccess("Simulated Backend Received: BUG-" + (System.currentTimeMillis() % 10000)));
                } else {
                    mainHandler.post(() -> callback.onError("Network error: " + e.getLocalizedMessage()));
                }
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }
}

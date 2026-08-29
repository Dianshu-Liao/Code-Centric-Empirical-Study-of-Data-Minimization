package com.example;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service for fetching remote data with secure HTTPS connections, data minimization,
 * and compliance logging for troubleshooting.
 */
public class ApiService {

    public interface ApiCallback {
        void onSuccess(PostModel post);
        void onError(String errorMessage);
    }

    private static final String ENDPOINT_URL = "https://jsonplaceholder.typicode.com/posts/1";
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public void fetchPost(final ApiCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection urlConnection = null;
            long startTime = System.currentTimeMillis();
            String method = "GET";

            try {
                URL url = new URL(ENDPOINT_URL);
                urlConnection = (HttpURLConnection) url.openConnection();
                urlConnection.setRequestMethod(method);
                urlConnection.setConnectTimeout(5000);
                urlConnection.setReadTimeout(5000);

                // Build request headers map for logging
                Map<String, String> requestHeaders = new HashMap<>();
                requestHeaders.put("Accept", "application/json");
                requestHeaders.put("User-Agent", "DataFetcherApp/1.0");
                urlConnection.setRequestProperty("Accept", "application/json");
                urlConnection.setRequestProperty("User-Agent", "DataFetcherApp/1.0");

                // Log sanitized request info
                NetworkLogger.logRequest(method, ENDPOINT_URL, requestHeaders);

                int responseCode = urlConnection.getResponseCode();
                long durationMs = System.currentTimeMillis() - startTime;

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(urlConnection.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder builder = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        builder.append(line);
                    }
                    reader.close();

                    String responseData = builder.toString();
                    
                    // Log sanitized response info
                    NetworkLogger.logResponse(method, ENDPOINT_URL, responseCode, durationMs, responseData.getBytes(StandardCharsets.UTF_8).length);

                    // Parse strictly required fields (Data Minimization)
                    JSONObject jsonObject = new JSONObject(responseData);
                    int id = jsonObject.optInt("id", 0);
                    String title = jsonObject.optString("title", "");
                    String body = jsonObject.optString("body", "");

                    PostModel post = new PostModel(id, title, body);
                    if (callback != null) {
                        callback.onSuccess(post);
                    }
                } else {
                    NetworkLogger.logResponse(method, ENDPOINT_URL, responseCode, durationMs, 0);
                    if (callback != null) {
                        callback.onError("Server returned response code: " + responseCode);
                    }
                }

            } catch (Exception e) {
                NetworkLogger.logError(method, ENDPOINT_URL, e);
                if (callback != null) {
                    callback.onError("Network error: " + e.getLocalizedMessage());
                }
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        });
    }

    public void shutdown() {
        if (!executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}

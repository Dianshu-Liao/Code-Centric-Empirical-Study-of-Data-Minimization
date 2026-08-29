package com.example;

import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ApiClient handles network requests and logs all request/response details for troubleshooting.
 */
public class ApiClient {

    private static final String TAG = "ApiClient";
    private final ExecutorService executorService;
    private final Handler mainHandler;
    private final NetworkLogger logger;

    public interface ApiCallback {
        void onSuccess(String rawResponse, ApiResponseModel parsedData, long durationMs);
        void onError(int statusCode, String errorMessage, long durationMs);
    }

    public ApiClient() {
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.logger = NetworkLogger.getInstance();
    }

    public void executeRequest(final String urlString, final String httpMethod, final String requestBody, final ApiCallback callback) {
        logger.log(NetworkLogger.LogType.INFO, TAG, "Initiating " + httpMethod + " request to: " + urlString);

        executorService.execute(() -> {
            HttpURLConnection urlConnection = null;
            long startTime = System.currentTimeMillis();
            int statusCode = -1;

            try {
                URL url = new URL(urlString);
                urlConnection = (HttpURLConnection) url.openConnection();
                urlConnection.setRequestMethod(httpMethod);
                urlConnection.setConnectTimeout(10000);
                urlConnection.setReadTimeout(10000);

                // Add standard request headers
                urlConnection.setRequestProperty("User-Agent", "API-Troubleshooter-Android/1.0");
                urlConnection.setRequestProperty("Accept", "application/json");
                if ("POST".equalsIgnoreCase(httpMethod) || "PUT".equalsIgnoreCase(httpMethod)) {
                    urlConnection.setRequestProperty("Content-Type", "application/json; utf-8");
                    urlConnection.setDoOutput(true);
                }

                // Log Request Details
                StringBuilder requestLog = new StringBuilder();
                requestLog.append("\n--- REQUEST DETAILS ---\n");
                requestLog.append("URL: ").append(urlString).append("\n");
                requestLog.append("Method: ").append(httpMethod).append("\n");
                requestLog.append("Headers:\n");
                for (Map.Entry<String, List<String>> header : urlConnection.getRequestProperties().entrySet()) {
                    requestLog.append("  ").append(header.getKey()).append(": ").append(header.getValue()).append("\n");
                }

                if (requestBody != null && !requestBody.trim().isEmpty() && urlConnection.getDoOutput()) {
                    requestLog.append("Body: ").append(requestBody).append("\n");
                    try (OutputStream os = urlConnection.getOutputStream()) {
                        byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                        os.write(input, 0, input.length);
                    }
                }
                logger.log(NetworkLogger.LogType.REQUEST, TAG, requestLog.toString());

                // Perform Connection & Measure Time
                urlConnection.connect();
                statusCode = urlConnection.getResponseCode();
                long durationMs = System.currentTimeMillis() - startTime;

                // Read Response Stream
                InputStream inputStream;
                if (statusCode >= 200 && statusCode < 300) {
                    inputStream = urlConnection.getInputStream();
                } else {
                    inputStream = urlConnection.getErrorStream();
                }

                String responseBody = "";
                if (inputStream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                    StringBuilder builder = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        builder.append(line).append("\n");
                    }
                    reader.close();
                    responseBody = builder.toString().trim();
                }

                // Log Response Details
                StringBuilder responseLog = new StringBuilder();
                responseLog.append("\n--- RESPONSE DETAILS ---\n");
                responseLog.append("Status Code: ").append(statusCode).append(" ").append(urlConnection.getResponseMessage()).append("\n");
                responseLog.append("Latency: ").append(durationMs).append(" ms\n");
                responseLog.append("Headers:\n");
                Map<String, List<String>> responseHeaders = urlConnection.getHeaderFields();
                if (responseHeaders != null) {
                    for (Map.Entry<String, List<String>> header : responseHeaders.entrySet()) {
                        if (header.getKey() != null) {
                            responseLog.append("  ").append(header.getKey()).append(": ").append(header.getValue()).append("\n");
                        }
                    }
                }
                responseLog.append("Payload:\n").append(responseBody.isEmpty() ? "(Empty Response)" : responseBody);

                if (statusCode >= 200 && statusCode < 300) {
                    logger.log(NetworkLogger.LogType.RESPONSE, TAG, responseLog.toString());

                    ApiResponseModel parsedModel = null;
                    try {
                        parsedModel = ApiResponseModel.fromJson(responseBody);
                    } catch (Exception e) {
                        logger.log(NetworkLogger.LogType.INFO, TAG, "Response body was not standard JSON model format: " + e.getMessage());
                    }

                    final String finalResponse = responseBody;
                    final ApiResponseModel finalModel = parsedModel;
                    mainHandler.post(() -> callback.onSuccess(finalResponse, finalModel, durationMs));
                } else {
                    logger.log(NetworkLogger.LogType.ERROR, TAG, responseLog.toString());
                    final String errorMsg = "HTTP Error " + statusCode + ": " + urlConnection.getResponseMessage();
                    mainHandler.post(() -> callback.onError(statusCode, errorMsg, durationMs));
                }

            } catch (Exception e) {
                long durationMs = System.currentTimeMillis() - startTime;
                String errorDetails = "Network Exception (" + e.getClass().getSimpleName() + "): " + e.getMessage();
                logger.log(NetworkLogger.LogType.ERROR, TAG, "\n--- REQUEST FAILED ---\n" + errorDetails + "\nDuration: " + durationMs + " ms");
                final int finalStatus = statusCode;
                mainHandler.post(() -> callback.onError(finalStatus, errorDetails, durationMs));
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        });
    }
}

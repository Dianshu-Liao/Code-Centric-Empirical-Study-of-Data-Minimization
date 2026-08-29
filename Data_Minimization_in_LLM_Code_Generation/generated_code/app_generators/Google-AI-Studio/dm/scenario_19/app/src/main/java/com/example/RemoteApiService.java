package com.example;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Handles network requests to remote services using locally stored API tokens.
 * Follows Android Data Minimization & Compliance Guidelines:
 * - Transmits only data strictly required for authentication and response.
 * - Suppresses logging of raw tokens, headers, or PII in request payloads.
 * - Restricts log outputs using BuildConfig.DEBUG flags.
 * - Executes requests asynchronously off the UI thread without persisting network cache or tokens.
 */
public class RemoteApiService {

    private static final String TAG = "RemoteApiService";
    // Demo endpoint for fetching user profile status or placeholder remote service payload
    private static final String SERVICE_URL = "https://httpbin.org/bearer";

    private final ExecutorService executorService;
    private final Handler mainThreadHandler;

    public interface ApiCallback {
        void onSuccess(String responseData);
        void onError(String errorMessage);
    }

    public RemoteApiService() {
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainThreadHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Calls remote service using the provided bearer token.
     *
     * @param apiToken Valid bearer token for authentication.
     * @param callback Callback notified on UI thread upon completion.
     */
    public void executeRemoteServiceCall(String apiToken, ApiCallback callback) {
        if (apiToken == null || apiToken.trim().isEmpty()) {
            notifyError("Missing API token. Request aborted.", callback);
            return;
        }

        executorService.execute(() -> {
            HttpURLConnection urlConnection = null;
            try {
                URL url = new URL(SERVICE_URL);
                urlConnection = (HttpURLConnection) url.openConnection();
                urlConnection.setRequestMethod("GET");
                urlConnection.setConnectTimeout(10000);
                urlConnection.setReadTimeout(10000);
                urlConnection.setUseCaches(false);

                // Attach token in Bearer authorization header
                urlConnection.setRequestProperty("Authorization", "Bearer " + apiToken);
                urlConnection.setRequestProperty("Accept", "application/json");

                logDebug("Executing request to remote endpoint");

                int statusCode = urlConnection.getResponseCode();
                InputStream inputStream = (statusCode >= 200 && statusCode < 300)
                        ? urlConnection.getInputStream()
                        : urlConnection.getErrorStream();

                String responseBody = readStream(inputStream);

                if (statusCode >= 200 && statusCode < 300) {
                    logDebug("Remote call successful with HTTP code " + statusCode);
                    notifySuccess(responseBody, callback);
                } else {
                    logDebug("Remote call failed with HTTP code " + statusCode);
                    notifyError("Service returned HTTP error code: " + statusCode, callback);
                }

            } catch (Exception e) {
                logError("Remote request execution failure", e);
                notifyError("Network error occurred: " + e.getLocalizedMessage(), callback);
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        });
    }

    private String readStream(InputStream inputStream) throws Exception {
        if (inputStream == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private void notifySuccess(String result, ApiCallback callback) {
        mainThreadHandler.post(() -> {
            if (callback != null) {
                callback.onSuccess(result);
            }
        });
    }

    private void notifyError(String error, ApiCallback callback) {
        mainThreadHandler.post(() -> {
            if (callback != null) {
                callback.onError(error);
            }
        });
    }

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }

    private void logError(String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable);
        }
    }
}

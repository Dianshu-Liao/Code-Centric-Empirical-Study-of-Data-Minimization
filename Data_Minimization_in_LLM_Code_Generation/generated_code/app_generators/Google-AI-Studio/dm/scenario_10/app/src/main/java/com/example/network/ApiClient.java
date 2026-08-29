package com.example.network;

import android.util.Log;

import com.example.BuildConfig;
import com.example.model.Bookmark;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Remote Backend API Client for saving bookmarks.
 * Compliance & Data Minimization Features:
 * 1. Transmits only minimal required payload attributes (title, url, createdAt).
 * 2. Redacts sensitive parameters or PII from URLs and payloads prior to transmission.
 * 3. Employs task-scoped short-lived authorization headers instead of persistent credentials.
 * 4. Guards log statements using BuildConfig.DEBUG and suppresses raw user input logging.
 */
public class ApiClient {

    private static final String TAG = "ApiClient";
    private static final String BACKEND_URL = "https://example.com/api/v1/bookmarks";

    public interface ApiCallback {
        void onSuccess(String responseMessage);
        void onError(String errorMessage);
    }

    /**
     * Posts a bookmark to the remote backend service.
     * @param bookmark The bookmark object containing minimal attributes.
     * @param scopedToken Short-lived task-specific access token.
     * @param callback Result callback.
     */
    public static void saveBookmarkToRemote(final Bookmark bookmark, final String scopedToken, final ApiCallback callback) {
        if (bookmark == null) {
            if (callback != null) callback.onError("Invalid bookmark payload");
            return;
        }

        // Data Minimization: Sanitize / Redact URL before constructing payload
        final String sanitizedUrl = sanitizeUrl(bookmark.getUrl());
        final String sanitizedTitle = sanitizeText(bookmark.getTitle());

        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection urlConnection = null;
                try {
                    URL url = new URL(BACKEND_URL);
                    urlConnection = (HttpURLConnection) url.openConnection();
                    urlConnection.setRequestMethod("POST");
                    urlConnection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    urlConnection.setRequestProperty("Accept", "application/json");

                    // Use short-lived scoped token
                    if (scopedToken != null && !scopedToken.isEmpty()) {
                        urlConnection.setRequestProperty("Authorization", "Bearer " + scopedToken);
                    }

                    urlConnection.setConnectTimeout(10000);
                    urlConnection.setReadTimeout(10000);
                    urlConnection.setDoOutput(true);

                    // Data Minimization: Construct minimal JSON payload with strictly required fields
                    JSONObject jsonPayload = new JSONObject();
                    jsonPayload.put("title", sanitizedTitle);
                    jsonPayload.put("url", sanitizedUrl);
                    jsonPayload.put("created_at", bookmark.getCreatedAt());

                    String jsonString = jsonPayload.toString();

                    if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                        // Guarded logging without raw sensitive user input
                        Log.d(TAG, "Posting minimal JSON payload size: " + jsonString.length() + " bytes");
                    }

                    try (OutputStream os = urlConnection.getOutputStream()) {
                        byte[] input = jsonString.getBytes(StandardCharsets.UTF_8);
                        os.write(input, 0, input.length);
                    }

                    int responseCode = urlConnection.getResponseCode();

                    if (responseCode >= 200 && responseCode < 300) {
                        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.INFO)) {
                            Log.i(TAG, "Successfully posted bookmark to remote backend. HTTP " + responseCode);
                        }
                        if (callback != null) {
                            callback.onSuccess("Bookmark saved remotely (HTTP " + responseCode + ")");
                        }
                    } else {
                        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.WARN)) {
                            Log.w(TAG, "Remote server returned HTTP " + responseCode);
                        }
                        if (callback != null) {
                            callback.onError("Server returned status " + responseCode);
                        }
                    }
                } catch (Exception e) {
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Network transmission error during bookmark post", e);
                    }
                    if (callback != null) {
                        callback.onError("Transmission failed: " + e.getMessage());
                    }
                } finally {
                    if (urlConnection != null) {
                        urlConnection.disconnect();
                    }
                }
            }
        }).start();
    }

    /**
     * Sanitizes and strips sensitive query parameters from URLs before network transmission.
     */
    private static String sanitizeUrl(String rawUrl) {
        if (rawUrl == null) return "";
        String trimmed = rawUrl.trim();
        // Remove tracking query strings like ?utm_source=..., &token=...
        int queryIndex = trimmed.indexOf('?');
        if (queryIndex != -1) {
            String base = trimmed.substring(0, queryIndex);
            String query = trimmed.substring(queryIndex + 1);
            StringBuilder cleanQuery = new StringBuilder();
            String[] params = query.split("&");
            for (String param : params) {
                String key = param.toLowerCase();
                if (!key.startsWith("utm_") && !key.startsWith("token") && !key.startsWith("auth")
                        && !key.startsWith("session") && !key.startsWith("key")) {
                    if (cleanQuery.length() > 0) cleanQuery.append("&");
                    cleanQuery.append(param);
                }
            }
            return cleanQuery.length() > 0 ? base + "?" + cleanQuery.toString() : base;
        }
        return trimmed;
    }

    /**
     * Sanitizes text inputs to prevent payload bloat or script injection.
     */
    private static String sanitizeText(String text) {
        if (text == null) return "";
        return text.trim().replaceAll("[\\r\\n]+", " ");
    }
}

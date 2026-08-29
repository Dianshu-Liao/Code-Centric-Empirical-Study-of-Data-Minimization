package com.example.bookmarkapp.network;

import android.util.Log;

import com.example.bookmarkapp.BuildConfig;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ApiClient {

    private static final String TAG = "ApiClient";
    // DATA MINIMIZATION: Data Transmission
    // Use an HTTPS endpoint to ensure data is encrypted in transit.
    private static final String MOCK_API_ENDPOINT = "https://example.com/api/bookmarks";

    /**
     * Simulates saving a bookmark to a remote backend.
     * In a real app, this would make a genuine network request.
     *
     * @param urlToSave The URL of the article to be bookmarked.
     * @return true if the operation was "successful", false otherwise.
     */
    public boolean saveBookmark(String urlToSave) {
        // This is a mock implementation. It simulates a network call.
        try {
            // DATA MINIMIZATION: Data Transmission
            // - Transmit only the data strictly required by the feature (the URL).
            // - Avoid bundling unrelated attributes.
            // - Remove or redact PII (none present here, but if there were, this is where it would happen).
            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("url", urlToSave);
            String payload = jsonPayload.toString();

            // DATA MINIMIZATION: Logging
            // Guard log statements to avoid leaking request payloads in production.
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Simulating network request to " + MOCK_API_ENDPOINT + " with payload: " + payload);
            }

            // Simulate network latency
            Thread.sleep(1000);

            // In a real implementation, you would use HttpURLConnection like this:
            /*
            URL url = new URL(MOCK_API_ENDPOINT);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            // DATA MINIMIZATION: Credential Scope
            // Use short-lived, task-specific tokens instead of long-lived credentials.
            // conn.setRequestProperty("Authorization", "Bearer " + getShortLivedAuthToken());
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = payload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            conn.disconnect();
            return responseCode == HttpURLConnection.HTTP_CREATED;
            */

            // For this mock, we just return true.
            return true;

        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Mock API call failed", e);
            }
            return false;
        }
    }
}

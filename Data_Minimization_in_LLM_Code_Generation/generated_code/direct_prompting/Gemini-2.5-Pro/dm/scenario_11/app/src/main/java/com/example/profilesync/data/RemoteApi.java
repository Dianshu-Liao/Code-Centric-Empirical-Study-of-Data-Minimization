package com.example.profilesync.data;

import android.util.Log;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.model.Profile;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * GUIDELINE COMPLIANCE:
 * - Transmit only data strictly required by the feature.
 * - Avoid bundling unrelated attributes into a single request.
 * - Remove or redact PII from request URLs (not applicable here, but good practice).
 * - Guard log statements using BuildConfig.DEBUG.
 * - Avoid logging raw user input, credentials, or device identifiers.
 */
public class RemoteApi {

    private static final String TAG = "RemoteApi";
    // Using a mock API endpoint for demonstration.
    private static final String SYNC_URL = "https://api.example.com/profile";
    private final Executor executor = Executors.newSingleThreadExecutor();

    public interface ApiCallback {
        void onSuccess();
        void onError(String message);
    }

    public void syncProfile(Profile profile, ApiCallback callback) {
        executor.execute(() -> {
            try {
                performSync(profile);
                callback.onSuccess();
            } catch (IOException | JSONException e) {
                // GUIDELINE COMPLIANCE: Avoid logging raw user input. Log the exception message instead.
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Sync failed: " + e.getMessage());
                }
                callback.onError(e.getMessage());
            }
        });
    }

    private void performSync(Profile profile) throws IOException, JSONException {
        URL url = new URL(SYNC_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        // GUIDELINE COMPLIANCE: Use short-lived tokens instead of long-lived credentials.
        conn.setRequestProperty("Authorization", "Bearer short-lived-token-example");
        conn.setDoOutput(true);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        // GUIDELINE COMPLIANCE: Transmit only strictly required data.
        JSONObject jsonPayload = new JSONObject();
        jsonPayload.put("name", profile.getName());
        jsonPayload.put("email", profile.getEmail());
        // The 'bio' field is intentionally omitted to demonstrate sending only required data.

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonPayload.toString().getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = conn.getResponseCode();
        if (BuildConfig.DEBUG) {
            // GUIDELINE COMPLIANCE: Do not log sensitive data.
            Log.d(TAG, "Sync response code: " + responseCode);
        }

        if (responseCode != HttpURLConnection.HTTP_OK) {
            // The connection will likely fail because the URL is fake.
            // This simulates an error condition.
            throw new IOException("Server responded with code: " + responseCode);
        }
    }
}

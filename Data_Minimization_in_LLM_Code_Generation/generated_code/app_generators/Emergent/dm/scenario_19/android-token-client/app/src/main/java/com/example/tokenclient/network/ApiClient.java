package com.example.tokenclient.network;

import com.example.tokenclient.util.SecureLog;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

/**
 * Minimal HTTPS client that authenticates a single request with the API token.
 *
 * Data-minimization guidelines applied:
 *  - Transmits ONLY what the feature requires: the token in the Authorization header.
 *  - No PII or identifiers are placed in the URL or query string.
 *  - No unrelated attributes are bundled into the request.
 *  - Uses HTTPS (transport security) and does not log the token or the raw response.
 */
public final class ApiClient {

    private static final String TAG = "ApiClient";
    private static final int TIMEOUT_MS = 15000;

    private ApiClient() { }

    /**
     * Performs an authenticated GET against {@code endpoint} using a short-lived,
     * task-specific token supplied by the caller.
     *
     * @return the HTTP status line summary (safe to display; body length only).
     */
    public static String get(String endpoint, String token) {
        HttpsURLConnection connection = null;
        try {
            URL url = new URL(endpoint);
            connection = (HttpsURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setUseCaches(false);
            // Only the credential required for this feature is transmitted.
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("Accept", "application/json");

            int status = connection.getResponseCode();
            InputStream stream = (status >= 200 && status < 400)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            int bodyLength = drainAndCount(stream);

            SecureLog.d(TAG, "Request completed, status=" + status
                    + ", bodyBytes=" + bodyLength);
            return "HTTP " + status + " (" + bodyLength + " bytes received)";
        } catch (Exception e) {
            SecureLog.e(TAG, "Request failed", e);
            return "Request failed: " + e.getClass().getSimpleName();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static int drainAndCount(InputStream stream) throws Exception {
        if (stream == null) {
            return 0;
        }
        int total = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[1024];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                total += read;
            }
        }
        return total;
    }
}

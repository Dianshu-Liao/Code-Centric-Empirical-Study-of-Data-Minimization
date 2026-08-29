package com.secureapi.app;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Thin HTTP repository.
 *
 * Sends the stored bearer token in an {@code Authorization} header.
 * Does NOT bundle unrelated attributes into the request body;
 * only the token is transmitted.
 *
 * All network I/O runs on a background thread (callers are
 * responsible for not calling these methods on the main thread).
 */
public final class ApiRepository {

    private static final String TAG = "ApiRepository";

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    /**
     * Result of an API call.
     */
    public static final class Result {
        public final int statusCode;
        @Nullable
        public final String body;
        @Nullable
        public final String errorMessage;

        Result(int statusCode, @Nullable String body, @Nullable String errorMessage) {
            this.statusCode = statusCode;
            this.body = body;
            this.errorMessage = errorMessage;
        }

        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }
    }

    /**
     * Execute an authenticated GET request to {@code endpointUrl}
     * with the supplied bearer token.
     *
     * @param endpointUrl The full HTTPS URL to call.
     * @param token       The bearer token (never logged).
     * @return A {@link Result} with status code, body, and optional error.
     */
    @WorkerThread
    @NonNull
    public Result executeGetRequest(@NonNull String endpointUrl, @NonNull String token) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpointUrl);

            // Enforce HTTPS at the code level as defence-in-depth
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return new Result(-1, null,
                        "Only HTTPS endpoints are accepted.");
            }

            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);

            // ---- Authorisation header: ONLY the token is sent ----
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");

            // Never send user-agent with device identifiers;
            // use a generic, non-identifying string.
            conn.setRequestProperty("User-Agent", "SecureApiClient/1.0");

            int statusCode = conn.getResponseCode();

            // Log status only in debug builds; NEVER log the token or full URL
            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "GET " + redactUrl(url) + " → " + statusCode);
            }

            String body = readStream(
                    statusCode < 400 ? conn.getInputStream() : conn.getErrorStream()
            );

            return new Result(statusCode, body, null);

        } catch (IOException e) {
            String msg = e.getMessage();
            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Network error (no URL/token logged)", e);
            }
            return new Result(-1, null,
                    msg != null ? msg : "Network error");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Execute an authenticated POST request with a minimal JSON body.
     */
    @WorkerThread
    @NonNull
    public Result executePostRequest(@NonNull String endpointUrl,
                                     @NonNull String token,
                                     @NonNull String jsonBody) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpointUrl);

            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return new Result(-1, null,
                        "Only HTTPS endpoints are accepted.");
            }

            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);

            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "SecureApiClient/1.0");

            // Write the body
            byte[] bodyBytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
                os.flush();
            }

            int statusCode = conn.getResponseCode();

            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "POST " + redactUrl(url) + " → " + statusCode);
            }

            String body = readStream(
                    statusCode < 400 ? conn.getInputStream() : conn.getErrorStream()
            );

            return new Result(statusCode, body, null);

        } catch (IOException e) {
            String msg = e.getMessage();
            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Network error", e);
            }
            return new Result(-1, null,
                    msg != null ? msg : "Network error");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ---- internal helpers ----

    /**
     * Read an InputStream into a String, clamping at 64 KiB to
     * bound resource usage.
     */
    @Nullable
    private String readStream(@Nullable InputStream is) throws IOException {
        if (is == null) return null;

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8))) {

            char[] buf = new char[4096];
            int total = 0;
            int n;
            while ((n = reader.read(buf)) != -1) {
                total += n;
                if (total > 64 * 1024) {    // 64 KiB cap
                    sb.append("\n[response truncated at 64 KiB]");
                    break;
                }
                sb.append(buf, 0, n);
            }
        }
        return sb.toString();
    }

    /**
     * Return a log-safe representation of the URL: scheme + host only.
     * Never log the full path or query string because it may contain
     * sensitive parameters.
     */
    @NonNull
    private static String redactUrl(@NonNull URL url) {
        return url.getProtocol() + "://" + url.getHost();
    }
}

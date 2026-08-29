package com.example.remotelogger;

import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class ApiClient {

    interface Callback {
        void onSuccess(@NonNull String body);
        void onError(@NonNull IOException e);
    }

    private static final String TAG = "ApiClient";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    // Public demo endpoint; no credentials, no user identifiers.
    private static final String ENDPOINT = "https://jsonplaceholder.typicode.com/todos/1";

    private ApiClient() {}

    static void fetchJson(@NonNull Callback callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ENDPOINT);

                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(10_000);
                conn.setInstanceFollowRedirects(false);

                // Minimal headers; do not send device identifiers or user data.
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                String contentType = conn.getHeaderField("Content-Type");

                // Log only non-sensitive metadata in debug builds.
                SafeLog.d(TAG, "Request: GET " + redactUrl(url.toString()));
                SafeLog.d(TAG, "Response: code=" + code + ", contentType=" + safeValue(contentType));

                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String body = readAll(is);

                // Avoid logging full body; log only size and a short prefix in debug.
                SafeLog.d(TAG, "Body: bytes=" + body.getBytes(StandardCharsets.UTF_8).length + ", prefix=" + prefix(body, 80));

                if (code >= 200 && code < 300) {
                    callback.onSuccess(body);
                } else {
                    callback.onError(new IOException("HTTP " + code));
                }
            } catch (IOException e) {
                SafeLog.d(TAG, "Network error: " + e.getClass().getSimpleName());
                callback.onError(e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static String readAll(InputStream is) throws IOException {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private static String prefix(String s, int max) {
        if (s == null) return "";
        s = s.replace('\n', ' ').replace('\r', ' ').trim();
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private static String safeValue(String s) {
        return s == null ? "" : s;
    }

    /**
     * Redact query parameters to avoid logging tokens/PII if ever added.
     */
    private static String redactUrl(String raw) {
        try {
            Uri u = Uri.parse(raw);
            Uri.Builder b = u.buildUpon().clearQuery();
            return b.build().toString();
        } catch (Exception ignored) {
            return "<redacted-url>";
        }
    }
}

package com.example.apilogger.util;

import android.util.Log;

import java.util.Locale;

/**
 * Centralised logging helper used for troubleshooting network requests
 * and responses. Every log line is tagged consistently so it can be
 * easily filtered in Logcat (e.g. `adb logcat -s ApiLogger`).
 */
public final class AppLogger {

    public static final String TAG = "ApiLogger";

    private AppLogger() {
        // Utility class - no instances.
    }

    /** Logs the details of an outgoing HTTP request. */
    public static void logRequest(String method, String url, long startTimeMillis) {
        Log.d(TAG, "──────────── REQUEST ────────────");
        Log.d(TAG, String.format(Locale.US, "→ %s %s", method, url));
        Log.d(TAG, String.format(Locale.US, "→ Started at: %d", startTimeMillis));
    }

    /** Logs the details of a received HTTP response. */
    public static void logResponse(String url, int statusCode, long durationMillis, String body) {
        Log.d(TAG, "──────────── RESPONSE ───────────");
        Log.d(TAG, String.format(Locale.US, "← URL: %s", url));
        Log.d(TAG, String.format(Locale.US, "← Status code: %d", statusCode));
        Log.d(TAG, String.format(Locale.US, "← Duration: %d ms", durationMillis));
        Log.d(TAG, String.format(Locale.US, "← Body length: %d chars",
                body == null ? 0 : body.length()));
        Log.d(TAG, "← Body preview: " + preview(body));
    }

    /** Logs an informational message. */
    public static void info(String message) {
        Log.i(TAG, message);
    }

    /** Logs an error together with its throwable for troubleshooting. */
    public static void error(String message, Throwable throwable) {
        Log.e(TAG, message, throwable);
    }

    private static String preview(String body) {
        if (body == null) {
            return "<null>";
        }
        int max = 500;
        if (body.length() <= max) {
            return body;
        }
        return body.substring(0, max) + "…(truncated)";
    }
}

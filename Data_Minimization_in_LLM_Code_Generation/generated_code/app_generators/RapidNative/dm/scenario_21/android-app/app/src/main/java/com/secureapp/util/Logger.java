package com.secureapp.util;

import android.util.Log;

import com.secureapp.BuildConfig;

/**
 * Production-safe logger.
 *
 * All log calls are gated by BuildConfig.DEBUG or Log.isLoggable().
 * Sensitive data (tokens, credentials, PII) MUST NOT be logged even in debug.
 */
public final class Logger {

    private static final String TAG = "SecureSession";

    private Logger() {
        throw new UnsupportedOperationException("Utility class — do not instantiate");
    }

    // --- Info / debug (suppressed in release) ---

    public static void debug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, sanitize(message));
        }
    }

    public static void info(String message) {
        if (Log.isLoggable(TAG, Log.INFO)) {
            Log.i(TAG, sanitize(message));
        }
    }

    // --- Warnings / errors (always logged, but sanitised) ---

    public static void warn(String message) {
        Log.w(TAG, sanitize(message));
    }

    public static void warn(String message, Throwable tr) {
        Log.w(TAG, sanitize(message), tr);
    }

    public static void error(String message) {
        Log.e(TAG, sanitize(message));
    }

    public static void error(String message, Throwable tr) {
        Log.e(TAG, sanitize(message), tr);
    }

    // --- Redaction ---

    /**
     * Strip anything that looks like a token, key, or credential from log output.
     * This is a coarse best-effort redactor — do NOT log secrets even with this.
     */
    private static String sanitize(String input) {
        if (input == null) return null;
        return input
                .replaceAll("[A-Za-z0-9+/=]{32,}", "***REDACTED***")
                .replaceAll("Bearer\\s+\\S+", "Bearer ***REDACTED***")
                .replaceAll("\"token\"\\s*:\\s*\"[^\"]+\"", "\"token\":\"***REDACTED***\"");
    }
}

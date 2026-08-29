package com.example;

import android.util.Log;

/**
 * Utility logger that enforces Data Minimization guidelines:
 * - Guards log statements using BuildConfig.DEBUG
 * - Suppresses logging of raw user input, sensitive coordinates, or credentials in release builds
 */
public class AppLogger {
    private static final String TAG = "NearbyWeather";

    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, sanitize(message));
        }
    }

    public static void e(String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, sanitize(message), throwable);
        }
    }

    /**
     * Sanitizes output to avoid logging raw coordinates or sensitive identifiers.
     */
    private static String sanitize(String input) {
        if (input == null) return "";
        // Redact exact coordinate patterns if any exist in string
        return input.replaceAll("(\\d+\\.\\d{4,})", "[REDACTED_COORD]");
    }
}

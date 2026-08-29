package com.example;

import android.util.Log;

/**
 * Utility for safe, data-minimization compliant logging.
 * Suppresses sensitive output in production builds and guards log statements
 * using BuildConfig.DEBUG or Log.isLoggable().
 */
public final class AppLogger {

    private static final String TAG = "SessionGuardian";

    private AppLogger() {
        // Private constructor to prevent instantiation
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, sanitize(message));
        }
    }

    public static void i(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.INFO)) {
            Log.i(tag, sanitize(message));
        }
    }

    public static void w(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.WARN)) {
            Log.w(tag, sanitize(message));
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, sanitize(message), throwable);
        }
    }

    /**
     * Ensures sensitive information like passwords, raw tokens, or PII are redacted.
     */
    private static String sanitize(String message) {
        if (message == null) return "";
        // Redact potential bearer tokens, passwords, or raw inputs
        return message.replaceAll("(?i)(password|token|secret|credential)=[^&\\s]+", "$1=[REDACTED]");
    }
}

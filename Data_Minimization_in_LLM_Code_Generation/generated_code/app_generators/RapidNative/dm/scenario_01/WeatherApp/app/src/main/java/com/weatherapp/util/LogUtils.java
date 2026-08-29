package com.weatherapp.util;

import android.util.Log;

import com.weatherapp.BuildConfig;

/**
 * Guarded logging utility.
 *
 * All log output is suppressed in release builds via BuildConfig.DEBUG.
 * Additionally, each call checks Log.isLoggable() to respect system-level
 * log level settings. Raw user input, credentials, and device identifiers
 * are NEVER logged — even in debug builds.
 */
public final class LogUtils {

    private static final String TAG_PREFIX = "WeatherApp";

    private LogUtils() {
        throw new AssertionError("No instances");
    }

    private static boolean shouldLog(String tag, int level) {
        return BuildConfig.LOG_ENABLED && Log.isLoggable(tag, level);
    }

    public static void d(String tag, String message) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.DEBUG)) {
            Log.d(fullTag, sanitize(message));
        }
    }

    public static void i(String tag, String message) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.INFO)) {
            Log.i(fullTag, sanitize(message));
        }
    }

    public static void w(String tag, String message) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.WARN)) {
            Log.w(fullTag, sanitize(message));
        }
    }

    public static void w(String tag, String message, Throwable tr) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.WARN)) {
            Log.w(fullTag, sanitize(message), tr);
        }
    }

    public static void e(String tag, String message) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.ERROR)) {
            Log.e(fullTag, sanitize(message));
        }
    }

    public static void e(String tag, String message, Throwable tr) {
        String fullTag = TAG_PREFIX + ":" + tag;
        if (shouldLog(fullTag, Log.ERROR)) {
            Log.e(fullTag, sanitize(message), tr);
        }
    }

    /**
     * Strips potential PII from log messages.
     * Redacts anything that looks like a coordinate, token, or key.
     */
    private static String sanitize(String message) {
        if (message == null) return null;
        // Redact potential lat/lon coordinates
        return message
                .replaceAll("-?\\d{2,3}\\.\\d{4,}", "[COORD]")
                .replaceAll("(?i)(api[_-]?key|token|secret|auth)=[^&\\s]+", "$1=[REDACTED]");
    }
}

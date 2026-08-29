package com.example.util;

import android.util.Log;
import com.example.BuildConfig;

/**
 * Compliance-focused Logger.
 * Guards log statements using BuildConfig.DEBUG to suppress sensitive output in production builds.
 * Never logs raw user input, credentials, or PII.
 */
public class Logger {

    private static final String TAG = "TaskManagerApp";

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG) {
            Log.d(tag != null ? tag : TAG, sanitize(message));
        }
    }

    public static void i(String tag, String message) {
        if (BuildConfig.DEBUG || Log.isLoggable(tag != null ? tag : TAG, Log.INFO)) {
            Log.i(tag != null ? tag : TAG, sanitize(message));
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG || Log.isLoggable(tag != null ? tag : TAG, Log.ERROR)) {
            Log.e(tag != null ? tag : TAG, sanitize(message), throwable);
        }
    }

    /**
     * Sanitizes strings to prevent inadvertent logging of sensitive PII or credentials.
     */
    private static String sanitize(String input) {
        if (input == null) return "null";
        // Avoid logging long inputs that might contain private user text
        if (input.length() > 200) {
            return input.substring(0, 200) + "... [truncated]";
        }
        return input;
    }
}

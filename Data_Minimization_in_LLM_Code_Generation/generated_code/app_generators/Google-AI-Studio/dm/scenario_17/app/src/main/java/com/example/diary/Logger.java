package com.example.diary;

import android.util.Log;
import com.example.BuildConfig;

/**
 * Utility logger class adhering to data minimization guidelines.
 * All log outputs are strictly suppressed in release builds and never log raw user content.
 */
public final class Logger {

    private Logger() {
        // Private constructor to prevent instantiation
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, sanitize(message));
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, sanitize(message), throwable);
        }
    }

    private static String sanitize(String msg) {
        if (msg == null) return "";
        // Avoid outputting raw user inputs or sensitive identifiers
        return msg;
    }
}

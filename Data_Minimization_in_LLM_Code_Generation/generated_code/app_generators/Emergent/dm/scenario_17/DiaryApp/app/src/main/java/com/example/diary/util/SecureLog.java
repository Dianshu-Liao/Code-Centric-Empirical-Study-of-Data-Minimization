package com.example.diary.util;

import android.util.Log;

import com.example.diary.BuildConfig;

/**
 * Logging wrapper enforcing data-minimization rules:
 *
 *  - All output is guarded by BuildConfig.DEBUG and Log.isLoggable() so nothing is
 *    emitted in release builds.
 *  - Callers must pass only non-sensitive, categorical messages. Raw user input,
 *    diary content, credentials, keys and device identifiers must never be passed in.
 *  - Release builds additionally strip these calls via ProGuard (-assumenosideeffects).
 */
public final class SecureLog {

    private SecureLog() {
    }

    private static boolean enabled(String tag) {
        return BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG);
    }

    public static void d(String tag, String message) {
        if (enabled(tag)) {
            Log.d(tag, message);
        }
    }

    public static void w(String tag, String message) {
        if (enabled(tag)) {
            Log.w(tag, message);
        }
    }

    public static void e(String tag, String message) {
        if (enabled(tag)) {
            Log.e(tag, message);
        }
    }
}

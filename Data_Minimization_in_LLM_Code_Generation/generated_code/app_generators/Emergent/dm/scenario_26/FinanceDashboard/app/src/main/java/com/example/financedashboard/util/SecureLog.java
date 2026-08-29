package com.example.financedashboard.util;

import android.util.Log;

import com.example.financedashboard.BuildConfig;

/**
 * Logging wrapper enforcing the data-minimization logging policy.
 * - Debug/info logs are emitted only in debug builds AND only when the tag is
 *   explicitly loggable ({@link Log#isLoggable}).
 * - Callers must NEVER pass raw credentials, tokens, PII, or device identifiers.
 * - Release builds strip d()/i() via ProGuard (see proguard-rules.pro).
 */
public final class SecureLog {

    private SecureLog() { }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    public static void i(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.INFO)) {
            Log.i(tag, message);
        }
    }

    /** Warnings/errors are retained but must carry no sensitive content. */
    public static void w(String tag, String message) {
        Log.w(tag, message);
    }

    public static void e(String tag, String message) {
        Log.e(tag, message);
    }
}

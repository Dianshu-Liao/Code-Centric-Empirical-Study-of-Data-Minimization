package com.example.sessionguard.util;

import android.util.Log;

import com.example.sessionguard.BuildConfig;

/**
 * Logging wrapper that suppresses sensitive output in production.
 *
 * Compliance:
 *  - Every debug/info statement is guarded by both {@link BuildConfig#DEBUG} and
 *    {@link Log#isLoggable(String, int)}.
 *  - Callers must never pass credentials, tokens, raw user input, or device identifiers.
 *    Log only coarse, non-sensitive context (e.g. exception class names).
 */
public final class SecureLog {

    private SecureLog() {
        // no instances
    }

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

    public static void e(String tag, String nonSensitiveMessage) {
        // Errors are only surfaced in debug builds; never include secrets in the message.
        if (BuildConfig.DEBUG) {
            Log.e(tag, nonSensitiveMessage);
        }
    }
}

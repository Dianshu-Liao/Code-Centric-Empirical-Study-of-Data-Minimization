package com.example.privatenotes.util;

import android.util.Log;

import com.example.privatenotes.BuildConfig;

/**
 * Logging wrapper enforcing the data-minimization logging rules:
 *
 *  - Every statement is gated on {@link BuildConfig#DEBUG} AND
 *    {@link Log#isLoggable}, so nothing is emitted in release builds.
 *  - Release builds additionally strip d/v/i/isLoggable via ProGuard
 *    (see proguard-rules.pro).
 *  - Callers must NEVER pass raw user input, note content, credentials or
 *    device identifiers to these methods. Log high-level events only.
 */
public final class SecureLog {

    private SecureLog() {}

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    /** Logs an event tag and the exception class only - never its message,
     *  which could echo sensitive data. */
    public static void e(String tag, String event, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, event + " (" + (t == null ? "null" : t.getClass().getSimpleName()) + ")");
        }
    }
}

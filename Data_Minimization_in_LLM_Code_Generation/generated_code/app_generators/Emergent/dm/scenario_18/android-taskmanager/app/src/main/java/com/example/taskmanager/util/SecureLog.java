package com.example.taskmanager.util;

import android.util.Log;

import com.example.taskmanager.BuildConfig;

/**
 * Central, minimization-aware logger.
 *
 * Rules enforced by contract and build config:
 *  - Debug/verbose/info output is emitted only when {@link BuildConfig#DEBUG}
 *    is true AND {@link Log#isLoggable} allows it; ProGuard strips these calls
 *    entirely from release builds.
 *  - Callers must NEVER pass raw task titles/notes, user input, credentials, or
 *    device identifiers. Only stable event tags/messages are logged.
 */
public final class SecureLog {

    private SecureLog() {}

    public static void d(String tag, String event) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, event);
        }
    }

    public static void i(String tag, String event) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.INFO)) {
            Log.i(tag, event);
        }
    }

    /** Errors are retained for crash diagnostics; still no sensitive payloads. */
    public static void e(String tag, String event, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, event, t);
        }
    }
}

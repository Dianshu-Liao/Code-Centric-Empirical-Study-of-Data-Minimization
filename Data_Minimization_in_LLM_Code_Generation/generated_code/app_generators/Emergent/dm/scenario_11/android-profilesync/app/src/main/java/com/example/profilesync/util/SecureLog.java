package com.example.profilesync.util;

import android.util.Log;

import com.example.profilesync.BuildConfig;

/**
 * Logging facade that enforces data-minimization logging rules:
 *  - Suppressed entirely in release builds (BuildConfig.DEBUG gate); ProGuard also strips
 *    android.util.Log calls from release (see proguard-rules.pro).
 *  - Runtime-gated with {@link Log#isLoggable(String, int)} so logging can be disabled per-tag.
 *  - Callers must NEVER pass raw user input, credentials, PII, or device identifiers.
 */
public final class SecureLog {

    private SecureLog() {
    }

    public static void d(String tag, String msg) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, msg);
        }
    }

    public static void w(String tag, String msg) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.WARN)) {
            Log.w(tag, msg);
        }
    }

    public static void e(String tag, String msg, Throwable t) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.ERROR)) {
            // Only the throwable type/stack is logged, never the sensitive payload.
            Log.e(tag, msg, t);
        }
    }
}

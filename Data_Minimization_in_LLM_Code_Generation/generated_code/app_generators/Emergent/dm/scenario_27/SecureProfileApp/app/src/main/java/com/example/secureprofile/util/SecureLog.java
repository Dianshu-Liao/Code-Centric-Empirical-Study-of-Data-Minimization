package com.example.secureprofile.util;

import android.util.Log;

import com.example.secureprofile.BuildConfig;

/**
 * Logging wrapper that suppresses sensitive output in production.
 *
 * Rules enforced:
 *  - Every log is guarded by BuildConfig.DEBUG and Log.isLoggable().
 *  - Callers must never pass raw credentials, tokens, or PII; use redact().
 *  - Release builds additionally strip these via proguard-rules.pro.
 */
public final class SecureLog {

    private SecureLog() {
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    public static void e(String tag, String message) {
        // Do not log raw exceptions/stack traces that may embed sensitive data.
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.ERROR)) {
            Log.e(tag, message);
        }
    }

    /** Redacts a sensitive value so its content never reaches the log stream. */
    public static String redact(String value) {
        if (value == null || value.isEmpty()) {
            return "<empty>";
        }
        return "<redacted:" + value.length() + " chars>";
    }
}

package com.example.tokenclient.util;

import android.util.Log;

import com.example.tokenclient.BuildConfig;

/**
 * Logging facade that suppresses all output in release builds.
 *
 * Data-minimization:
 *  - Every call is guarded by {@link BuildConfig#DEBUG}.
 *  - Callers must never pass raw tokens, credentials, PII or device identifiers.
 *  - ProGuard additionally strips android.util.Log from release binaries.
 */
public final class SecureLog {

    private SecureLog() { }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message);
        }
    }

    public static void e(String tag, String message, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, message, t);
        }
    }
}

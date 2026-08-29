package com.example.draftmessages.util;

import android.util.Log;

import com.example.draftmessages.BuildConfig;

/**
 * Logging wrapper for data minimization.
 *
 * Guidelines followed:
 *  - Every statement is guarded by {@link BuildConfig#DEBUG} so nothing is
 *    emitted in release builds.
 *  - Callers MUST pass only non-sensitive metadata (never raw draft content,
 *    credentials, or identifiers).
 */
public final class SecureLog {

    private SecureLog() {
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message);
        }
    }

    public static void w(String tag, String message) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, message);
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, message, throwable);
        }
    }
}

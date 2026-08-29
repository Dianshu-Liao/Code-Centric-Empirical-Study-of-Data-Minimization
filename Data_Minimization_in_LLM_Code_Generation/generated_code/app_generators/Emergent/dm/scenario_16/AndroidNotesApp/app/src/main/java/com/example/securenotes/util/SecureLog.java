package com.example.securenotes.util;

import android.util.Log;

import com.example.securenotes.BuildConfig;

/**
 * Logging wrapper enforcing the data-minimization logging policy.
 *
 * Compliance:
 *  - Every statement is guarded by {@link BuildConfig#DEBUG} so nothing is
 *    emitted in production builds (the ProGuard rules additionally strip these
 *    calls entirely from release binaries).
 *  - Callers must pass only non-sensitive, structural messages. Raw user input,
 *    note contents, credentials and device identifiers must never be passed in.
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

    public static void w(String tag, String message) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, message);
        }
    }
}

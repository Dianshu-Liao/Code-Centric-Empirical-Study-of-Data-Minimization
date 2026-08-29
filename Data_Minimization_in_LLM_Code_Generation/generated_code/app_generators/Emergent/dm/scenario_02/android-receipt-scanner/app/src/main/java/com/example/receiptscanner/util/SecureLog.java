package com.example.receiptscanner.util;

import android.util.Log;

import com.example.receiptscanner.BuildConfig;

/**
 * Logging facade.
 *
 * Compliance (logging minimization):
 *  - Every statement is gated by {@link BuildConfig#DEBUG}, so no output is
 *    emitted in release builds (ProGuard additionally strips android.util.Log).
 *  - Callers must NEVER pass raw user input, credentials, PII or device
 *    identifiers into these methods; only high-level, non-sensitive messages.
 */
public final class SecureLog {

    private static final String TAG = "ReceiptScanner";

    private SecureLog() { }

    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    public static void i(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.INFO)) {
            Log.i(TAG, message);
        }
    }

    public static void e(String message, Throwable t) {
        if (BuildConfig.DEBUG) {
            // Log only the message + throwable type, never sensitive payloads.
            Log.e(TAG, message + " (" + t.getClass().getSimpleName() + ")");
        }
    }
}

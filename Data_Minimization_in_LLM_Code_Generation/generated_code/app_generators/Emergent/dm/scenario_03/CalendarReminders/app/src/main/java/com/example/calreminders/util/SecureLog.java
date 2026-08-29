package com.example.calreminders.util;

import android.util.Log;

import com.example.calreminders.BuildConfig;

/**
 * Logging facade that enforces the data-minimization logging policy:
 *   - All statements are gated on BuildConfig.DEBUG so nothing is emitted in
 *     release builds (belt-and-suspenders with the ProGuard log stripping).
 *   - Callers must never pass raw user input, credentials, identifiers, event
 *     titles or locations. Only coarse, non-sensitive diagnostic messages.
 */
public final class SecureLog {

    private static final String TAG = "CalReminders";

    private SecureLog() {
    }

    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    public static void e(String message, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, t);
        }
    }
}

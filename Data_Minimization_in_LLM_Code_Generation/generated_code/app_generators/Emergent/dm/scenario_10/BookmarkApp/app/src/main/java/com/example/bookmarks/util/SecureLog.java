package com.example.bookmarks.util;

import android.util.Log;

import com.example.bookmarks.BuildConfig;

/**
 * DATA MINIMIZATION (logging):
 * All logging routes through here so it can be suppressed in production.
 * - Debug/info logs are compiled out unless BuildConfig.DEBUG AND the tag is
 *   explicitly enabled via Log.isLoggable (adb setprop log.tag.Bookmarks DEBUG).
 * - Never pass raw user input, URLs, credentials, or device identifiers here.
 */
public final class SecureLog {

    private static final String TAG = "Bookmarks";

    private SecureLog() {
    }

    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    /** Errors are logged only in debug builds; production stays silent. */
    public static void e(String message, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, t);
        }
    }
}

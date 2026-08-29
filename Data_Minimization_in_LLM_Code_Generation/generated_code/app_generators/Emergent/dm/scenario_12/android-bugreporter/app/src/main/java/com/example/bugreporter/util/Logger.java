package com.example.bugreporter.util;

import android.util.Log;

import com.example.bugreporter.BuildConfig;

/**
 * Logging facade for data-minimization compliance.
 *
 * <ul>
 *   <li>Every call is guarded by {@link BuildConfig#DEBUG} and
 *       {@link Log#isLoggable} so nothing is emitted in release builds.</li>
 *   <li>Callers must pass only non-sensitive, structural messages. Raw user
 *       input, credentials, tokens and device identifiers must never be
 *       passed to these methods.</li>
 * </ul>
 */
public final class Logger {

    private static final String TAG = "BugReporter";

    private Logger() {
    }

    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    public static void w(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.WARN)) {
            Log.w(TAG, message);
        }
    }
}

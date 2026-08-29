package com.example.biometricauth.util;

import android.util.Log;

import com.example.biometricauth.BuildConfig;

/**
 * Logging wrapper for data minimization.
 *
 * <ul>
 *   <li>All output is guarded by {@link BuildConfig#DEBUG} and
 *       {@link Log#isLoggable(String, int)} so nothing is emitted in release builds.</li>
 *   <li>Callers must never pass raw user input, credentials, tokens, cipher text,
 *       or device identifiers. Only high-level, non-sensitive state is logged.</li>
 * </ul>
 *
 * In release builds ProGuard additionally strips {@link Log} calls entirely.
 */
public final class SecureLog {

    private SecureLog() { }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    public static void w(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.WARN)) {
            Log.w(tag, message);
        }
    }

    /**
     * Error logging without attaching the throwable message/stack, which could
     * contain sensitive context. Only a static, developer-supplied message is logged.
     */
    public static void e(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.ERROR)) {
            Log.e(tag, message);
        }
    }
}

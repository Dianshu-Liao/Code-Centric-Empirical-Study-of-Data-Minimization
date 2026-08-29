package com.example.otpvault.util;

import android.util.Log;

import com.example.otpvault.BuildConfig;

/**
 * Logging facade that enforces the data-minimization logging rules:
 * <ul>
 *     <li>All output is guarded by {@link BuildConfig#DEBUG} so nothing is emitted
 *         in release builds (ProGuard additionally strips {@link Log} calls).</li>
 *     <li>Callers must never pass raw user input, verification codes, credentials or
 *         device identifiers. This facade only accepts short, non-sensitive status
 *         messages.</li>
 * </ul>
 */
public final class SecureLog {

    private static final String TAG = "OtpVault";

    private SecureLog() {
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

    /**
     * Logs a non-sensitive status string plus the throwable's class name only.
     * The throwable message is deliberately NOT logged because it may echo input.
     */
    public static void e(String message, Throwable t) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.ERROR)) {
            Log.e(TAG, message + " [" + (t == null ? "null" : t.getClass().getSimpleName()) + "]");
        }
    }
}

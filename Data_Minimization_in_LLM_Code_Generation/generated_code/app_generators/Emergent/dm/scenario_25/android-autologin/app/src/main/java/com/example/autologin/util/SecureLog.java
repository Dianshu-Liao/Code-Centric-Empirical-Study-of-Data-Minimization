package com.example.autologin.util;

import android.util.Log;

import com.example.autologin.BuildConfig;

/**
 * Logging wrapper for data minimization.
 *
 * <ul>
 *   <li>Every call is gated by {@link BuildConfig#DEBUG} and
 *       {@link Log#isLoggable(String, int)} so no output is produced in
 *       release builds.</li>
 *   <li>Callers must NEVER pass raw credentials, user input or device
 *       identifiers here — only coarse, non-sensitive state messages.</li>
 *   <li>ProGuard additionally strips {@code android.util.Log} in release
 *       builds as a defence-in-depth measure (see proguard-rules.pro).</li>
 * </ul>
 */
public final class SecureLog {

    private static final String TAG = "AutoLogin";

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
     * Logs an error WITHOUT the throwable's message/stack to avoid leaking
     * data that may have been embedded in exceptions. Only the exception
     * class name is recorded, and only in debug builds.
     */
    public static void e(String message, Throwable t) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.ERROR)) {
            Log.e(TAG, message + " [" + t.getClass().getSimpleName() + "]");
        }
    }
}

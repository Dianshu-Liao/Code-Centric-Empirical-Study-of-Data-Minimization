package com.example.encryptednotes.util;

import android.util.Log;

import com.example.encryptednotes.BuildConfig;

/**
 * Logging wrapper for data-minimization compliance.
 *
 * <ul>
 *   <li>All calls are guarded by {@link BuildConfig#DEBUG} so nothing is
 *       emitted in release builds.</li>
 *   <li>ProGuard additionally strips {@code android.util.Log} in release
 *       (see proguard-rules.pro) as a second line of defence.</li>
 *   <li>Callers MUST NOT pass raw note content, keys or device identifiers.
 *       Only opaque, non-sensitive status strings should be logged.</li>
 * </ul>
 */
public final class SecureLog {

    private SecureLog() {}

    public static void d(String tag, String msg) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, msg);
        }
    }

    public static void w(String tag, String msg) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, msg);
        }
    }

    /**
     * Logs an error WITHOUT the throwable message/stacktrace to avoid leaking
     * plaintext or key material that a crypto exception might carry.
     */
    public static void e(String tag, String msg) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, msg);
        }
    }
}

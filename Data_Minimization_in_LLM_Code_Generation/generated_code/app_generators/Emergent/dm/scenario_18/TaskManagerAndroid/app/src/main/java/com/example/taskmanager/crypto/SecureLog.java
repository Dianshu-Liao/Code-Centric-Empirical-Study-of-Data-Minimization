package com.example.taskmanager.crypto;

import android.util.Log;

import com.example.taskmanager.BuildConfig;

/**
 * Logging wrapper enforcing the data-minimization logging guidelines:
 *
 *  - All output is guarded by BuildConfig.DEBUG AND Log.isLoggable(), so nothing
 *    is emitted in production builds (and ProGuard strips the calls entirely).
 *  - Callers must pass only developer-authored, non-sensitive messages. Raw user
 *    input, credentials, task contents and device identifiers must never be
 *    passed in.
 */
public final class SecureLog {

    private SecureLog() { }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    public static void e(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.ERROR)) {
            Log.e(tag, message);
        }
    }
}

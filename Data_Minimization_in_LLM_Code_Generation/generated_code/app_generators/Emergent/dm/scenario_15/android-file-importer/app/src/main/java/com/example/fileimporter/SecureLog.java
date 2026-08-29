package com.example.fileimporter;

import android.util.Log;

/**
 * Logging wrapper enforcing data-minimization rules for system (logcat) output:
 *
 *  - Every statement is guarded by {@code BuildConfig.DEBUG} AND
 *    {@code Log.isLoggable()}, so nothing is written in release builds.
 *  - Callers must pass only generic, non-sensitive status text. Raw user input,
 *    file contents, file paths/names, credentials and device identifiers are
 *    never routed through here.
 *
 * User-facing, on-screen messages are handled separately (see {@link LogEntry})
 * and never reach the system log.
 */
final class SecureLog {

    private static final String TAG = "FileImporter";

    private SecureLog() {
    }

    /** Non-sensitive progress/status message. Stripped from release builds. */
    static void progress(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    /**
     * Error condition. The throwable is logged only in debug builds; the message
     * must describe the failure category, not the offending data.
     */
    static void error(String message, Throwable t) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.WARN)) {
            Log.w(TAG, message, t);
        }
    }
}

package com.example.documentlister;

import android.util.Log;

/**
 * Centralized logging helper.
 *
 * Data-minimization compliance:
 *  - Every call site is guarded by {@link BuildConfig#DEBUG} so that no diagnostic
 *    output is emitted in release builds (release logging is additionally stripped
 *    by ProGuard, see proguard-rules.pro).
 *  - Callers must NEVER pass raw user input, credentials, or device identifiers.
 *    This app only logs coarse, non-sensitive lifecycle/flow markers.
 */
final class Logger {

    private static final String TAG = "DocumentLister";

    private Logger() {
        // no instances
    }

    static void d(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }

    static void w(String message) {
        if (BuildConfig.DEBUG) {
            Log.w(TAG, message);
        }
    }
}

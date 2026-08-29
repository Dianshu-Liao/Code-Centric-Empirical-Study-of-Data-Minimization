package com.example.remotelogger;

import android.util.Log;

import androidx.annotation.NonNull;

final class SafeLog {
    private SafeLog() {}

    static void d(@NonNull String tag, @NonNull String msg) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, msg);
        } else if (BuildConfig.DEBUG) {
            // If loggable not configured, still allow debug logs in debug builds.
            Log.d(tag, msg);
        }
    }
}

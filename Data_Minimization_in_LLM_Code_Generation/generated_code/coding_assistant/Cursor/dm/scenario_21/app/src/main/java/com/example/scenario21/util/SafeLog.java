package com.example.scenario21.util;

import android.util.Log;

import com.example.scenario21.BuildConfig;

public final class SafeLog {
    private SafeLog() {
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && BuildConfig.ENABLE_SENSITIVE_LOGGING && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.ERROR)) {
            Log.e(tag, message, throwable);
        }
    }
}

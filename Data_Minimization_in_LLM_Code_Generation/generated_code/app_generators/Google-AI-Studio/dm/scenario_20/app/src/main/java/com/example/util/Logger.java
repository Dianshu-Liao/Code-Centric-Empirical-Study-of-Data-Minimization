package com.example.util;

import android.util.Log;
import com.example.BuildConfig;

public final class Logger {
    private Logger() {}

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message);
        }
    }
}

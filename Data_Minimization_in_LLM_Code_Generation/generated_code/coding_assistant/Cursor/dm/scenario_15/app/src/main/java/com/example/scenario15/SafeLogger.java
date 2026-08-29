package com.example.scenario15;

import android.util.Log;

public final class SafeLogger {

    private static final String TAG = "Scenario15Importer";

    private SafeLogger() {
    }

    public static void info(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.INFO)) {
            Log.i(TAG, message);
        }
    }

    public static void error(String message, Throwable throwable) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.ERROR)) {
            if (throwable == null) {
                Log.e(TAG, message);
            } else {
                Log.e(TAG, message + " | " + throwable.getClass().getSimpleName());
            }
        }
    }
}

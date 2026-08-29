package com.example.scenario13;

import android.util.Log;

public final class AuthLogger {
    private static final String TAG = "AuthFlow";

    private AuthLogger() {
    }

    public static void logFailure(String reasonCode, int httpStatus, Throwable error) {
        if (!BuildConfig.DEBUG && !Log.isLoggable(TAG, Log.DEBUG)) {
            return;
        }

        StringBuilder sb = new StringBuilder("Authentication failed. code=")
                .append(reasonCode)
                .append(", status=")
                .append(httpStatus);

        if (error != null && error.getClass() != null) {
            sb.append(", ex=").append(error.getClass().getSimpleName());
        }

        Log.d(TAG, sb.toString());
    }
}

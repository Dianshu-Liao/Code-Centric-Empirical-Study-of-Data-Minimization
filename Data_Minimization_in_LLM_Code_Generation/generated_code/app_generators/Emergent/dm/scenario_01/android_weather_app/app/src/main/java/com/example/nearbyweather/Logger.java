package com.example.nearbyweather;

import android.util.Log;

/**
 * Centralised logging wrapper enforcing the data-minimization logging policy:
 *
 *  - Every statement is guarded by {@link BuildConfig#DEBUG} AND
 *    {@link Log#isLoggable(String, int)} so nothing is emitted in release builds.
 *  - Callers must never pass raw user input, credentials, coordinates, or device
 *    identifiers. Only coarse, non-identifying diagnostic strings belong here.
 *  - release builds additionally have Log.* stripped by ProGuard (see
 *    proguard-rules.pro) as defence in depth.
 */
final class Logger {

    private static final String TAG = "NearbyWeather";

    private Logger() { }

    static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    static void w(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.WARN)) {
            Log.w(TAG, message);
        }
    }
}

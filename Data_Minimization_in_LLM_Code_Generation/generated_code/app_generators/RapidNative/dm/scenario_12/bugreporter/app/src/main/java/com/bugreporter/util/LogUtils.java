package com.bugreporter.util;

import android.util.Log;

import com.bugreporter.BuildConfig;

/**
 * Logging utility that suppresses all output in release builds.
 * <p>
 * Every log call is guarded by {@link BuildConfig#ENABLE_LOGGING}, which is
 * {@code true} only in {@code debug} build type. This ensures no sensitive
 * data leaks through logcat in production.
 * <p>
 * <b>Redaction rule:</b> callers must never pass raw user input, credentials,
 * or device identifiers directly — use tokenised / truncated values instead.
 */
public final class LogUtils {

    private LogUtils() {
        // utility class
    }

    public static boolean isDebug() {
        return BuildConfig.ENABLE_LOGGING;
    }

    public static void d(String tag, String msg) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(tag, msg);
        }
    }

    public static void d(String tag, String msg, Throwable tr) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(tag, msg, tr);
        }
    }

    public static void i(String tag, String msg) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.i(tag, msg);
        }
    }

    public static void w(String tag, String msg) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.w(tag, msg);
        }
    }

    public static void w(String tag, String msg, Throwable tr) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.w(tag, msg, tr);
        }
    }

    public static void e(String tag, String msg) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.e(tag, msg);
        }
    }

    public static void e(String tag, String msg, Throwable tr) {
        if (BuildConfig.ENABLE_LOGGING) {
            Log.e(tag, msg, tr);
        }
    }
}

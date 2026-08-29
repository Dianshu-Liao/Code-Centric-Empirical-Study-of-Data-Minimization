package com.example.profilesync.util;

import android.util.Log;

import com.example.profilesync.BuildConfig;

public final class LogUtil {
    private LogUtil() {}

    public static void d(String tag, String msg) {
        if (BuildConfig.DEBUG) Log.d(tag, msg);
    }

    public static void e(String tag, String msg, Throwable t) {
        if (BuildConfig.DEBUG) Log.e(tag, msg, t);
    }
}

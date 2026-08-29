package com.example.taskmanager.prefs;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String FILE = "prefs";
    private static final String KEY_INCLUDE_COMPLETED = "include_completed";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";

    public static boolean includeCompleted(Context c) {
        return sp(c).getBoolean(KEY_INCLUDE_COMPLETED, false);
    }

    public static void setIncludeCompleted(Context c, boolean v) {
        sp(c).edit().putBoolean(KEY_INCLUDE_COMPLETED, v).apply();
    }

    public static boolean notificationsEnabled(Context c) {
        return sp(c).getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public static void setNotificationsEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, v).apply();
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}

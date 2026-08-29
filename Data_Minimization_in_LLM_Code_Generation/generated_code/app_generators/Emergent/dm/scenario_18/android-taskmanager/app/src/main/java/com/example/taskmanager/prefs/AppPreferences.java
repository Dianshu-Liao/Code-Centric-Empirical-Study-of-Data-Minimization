package com.example.taskmanager.prefs;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Non-sensitive UI/config preferences only.
 *
 * Data-minimization note: by design NO PII, credential, token, or persistent
 * identifier is ever stored here — only user-continuity settings (theme, sort
 * order, retention window, reminders-enabled flag). This file is the one item
 * intentionally retained in backups. {@link #clear(Context)} participates in
 * the systematic reset/cleanup policy.
 */
public final class AppPreferences {

    public static final String FILE = "task_manager_settings";

    private static final String KEY_DARK_THEME = "dark_theme";
    private static final String KEY_SORT_COMPLETED_LAST = "sort_completed_last";
    private static final String KEY_RETENTION_DAYS = "retention_days";
    private static final String KEY_REMINDERS_ENABLED = "reminders_enabled";

    private static final int DEFAULT_RETENTION_DAYS = 30;

    private AppPreferences() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean isDarkTheme(Context ctx) {
        return prefs(ctx).getBoolean(KEY_DARK_THEME, false);
    }

    public static void setDarkTheme(Context ctx, boolean value) {
        prefs(ctx).edit().putBoolean(KEY_DARK_THEME, value).apply();
    }

    public static boolean sortCompletedLast(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SORT_COMPLETED_LAST, true);
    }

    public static void setSortCompletedLast(Context ctx, boolean value) {
        prefs(ctx).edit().putBoolean(KEY_SORT_COMPLETED_LAST, value).apply();
    }

    public static int getRetentionDays(Context ctx) {
        return prefs(ctx).getInt(KEY_RETENTION_DAYS, DEFAULT_RETENTION_DAYS);
    }

    public static void setRetentionDays(Context ctx, int days) {
        prefs(ctx).edit().putInt(KEY_RETENTION_DAYS, Math.max(1, days)).apply();
    }

    public static boolean remindersEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_REMINDERS_ENABLED, false);
    }

    public static void setRemindersEnabled(Context ctx, boolean value) {
        prefs(ctx).edit().putBoolean(KEY_REMINDERS_ENABLED, value).apply();
    }

    /** Removes all settings (part of the reset/logout cleanup audit). */
    public static void clear(Context ctx) {
        prefs(ctx).edit().clear().apply();
    }
}

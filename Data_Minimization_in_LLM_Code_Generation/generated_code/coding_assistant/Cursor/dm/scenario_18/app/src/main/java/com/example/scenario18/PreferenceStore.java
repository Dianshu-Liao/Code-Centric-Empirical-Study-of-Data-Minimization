package com.example.scenario18;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceStore {
    private static final String PREF_FILE = "task_prefs";
    private static final String KEY_REMINDERS_ENABLED = "reminders_enabled";
    private static final String KEY_RETENTION_DAYS = "retention_days";
    private static final String KEY_DEFAULT_REMINDER_MINUTES = "default_reminder_minutes";

    private static final int DEFAULT_RETENTION_DAYS = 30;
    private static final int DEFAULT_REMINDER_MINUTES = 15;

    private final SharedPreferences preferences;

    public PreferenceStore(Context context) {
        preferences = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public boolean areRemindersEnabled() {
        return preferences.getBoolean(KEY_REMINDERS_ENABLED, false);
    }

    public void setRemindersEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply();
    }

    public int getRetentionDays() {
        return preferences.getInt(KEY_RETENTION_DAYS, DEFAULT_RETENTION_DAYS);
    }

    public void setRetentionDays(int days) {
        int safe = Math.max(1, Math.min(365, days));
        preferences.edit().putInt(KEY_RETENTION_DAYS, safe).apply();
    }

    public int getDefaultReminderMinutes() {
        return preferences.getInt(KEY_DEFAULT_REMINDER_MINUTES, DEFAULT_REMINDER_MINUTES);
    }

    public void setDefaultReminderMinutes(int minutes) {
        int safe = Math.max(1, Math.min(7 * 24 * 60, minutes));
        preferences.edit().putInt(KEY_DEFAULT_REMINDER_MINUTES, safe).apply();
    }
}

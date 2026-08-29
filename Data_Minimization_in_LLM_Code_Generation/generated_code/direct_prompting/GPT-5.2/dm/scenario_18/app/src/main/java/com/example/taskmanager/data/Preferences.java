package com.example.taskmanager.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

public class Preferences {

    private static final String PREFS = "prefs";
    private static final String KEY_SHOW_COMPLETED = "show_completed";
    private static final String KEY_RETENTION_DAYS = "retention_days";

    private final SharedPreferences sp;

    public Preferences(@NonNull Context context) {
        sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean getShowCompleted() {
        return sp.getBoolean(KEY_SHOW_COMPLETED, true);
    }

    public void setShowCompleted(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_COMPLETED, value).apply();
    }

    public int getRetentionDays() {
        return sp.getInt(KEY_RETENTION_DAYS, 30);
    }

    public void setRetentionDays(int days) {
        sp.edit().putInt(KEY_RETENTION_DAYS, days).apply();
    }
}

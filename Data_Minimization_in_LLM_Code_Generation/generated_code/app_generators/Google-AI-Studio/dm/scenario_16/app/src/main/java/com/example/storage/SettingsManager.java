package com.example.storage;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.model.AppSettings;

public class SettingsManager {

    private static final String PREF_NAME = "app_settings";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_RETENTION_DAYS = "retention_days";
    private static final String KEY_HARDWARE_ENCRYPTION = "hardware_encryption";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public AppSettings getSettings() {
        boolean darkMode = prefs.getBoolean(KEY_DARK_MODE, false);
        int retentionDays = prefs.getInt(KEY_RETENTION_DAYS, 30);
        boolean hardwareEncryption = prefs.getBoolean(KEY_HARDWARE_ENCRYPTION, false);
        return new AppSettings(darkMode, retentionDays, hardwareEncryption);
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public void setRetentionDays(int days) {
        prefs.edit().putInt(KEY_RETENTION_DAYS, days).apply();
    }

    public void setHardwareEncryption(boolean enabled) {
        prefs.edit().putBoolean(KEY_HARDWARE_ENCRYPTION, enabled).apply();
    }

    /**
     * Complete local data retention audit & wipe for user settings.
     */
    public void clearAllSettings() {
        prefs.edit().clear().apply();
    }
}

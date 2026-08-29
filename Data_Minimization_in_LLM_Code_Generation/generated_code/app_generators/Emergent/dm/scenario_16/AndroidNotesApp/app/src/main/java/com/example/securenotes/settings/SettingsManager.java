package com.example.securenotes.settings;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Non-sensitive app configuration.
 *
 * Compliance:
 *  - Stores ONLY non-sensitive preferences (theme, biometric-lock toggle,
 *    retention window). No PII, no credentials, no device identifiers.
 *  - This is the only preferences file included in backups (see backup_rules).
 *  - {@link #reset()} clears all settings for the data-reset flow.
 */
public final class SettingsManager {

    private static final String PREFS = "app_settings";

    private static final String KEY_DARK_THEME = "dark_theme";
    private static final String KEY_BIOMETRIC_LOCK = "biometric_lock";
    private static final String KEY_RETENTION_DAYS = "retention_days";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isDarkTheme() {
        return prefs.getBoolean(KEY_DARK_THEME, false);
    }

    public void setDarkTheme(boolean value) {
        prefs.edit().putBoolean(KEY_DARK_THEME, value).apply();
    }

    public boolean isBiometricLock() {
        return prefs.getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setBiometricLock(boolean value) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, value).apply();
    }

    /** 0 = never delete. */
    public int getRetentionDays() {
        return prefs.getInt(KEY_RETENTION_DAYS, 0);
    }

    public void setRetentionDays(int days) {
        prefs.edit().putInt(KEY_RETENTION_DAYS, days).apply();
    }

    public void reset() {
        prefs.edit().clear().apply();
    }
}

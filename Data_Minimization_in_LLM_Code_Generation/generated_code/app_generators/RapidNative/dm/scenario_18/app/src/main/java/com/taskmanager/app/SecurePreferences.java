package com.taskmanager.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Encrypted SharedPreferences wrapper.
 *
 * Uses AndroidKeyStore-backed encryption via EncryptedSharedPreferences
 * to protect user preference data at rest. Keys are hardware-backed and
 * never stored in application-accessible storage.
 *
 * Stores only user-configurable preferences — no credentials, tokens, or PII.
 */
public final class SecurePreferences {

    private static final String PREFS_NAME = "com.taskmanager.app_preferences";

    // Preference keys
    public static final String KEY_THEME = "theme";
    public static final String KEY_SORT_COLUMN = "sort_column";
    public static final String KEY_SORT_ASCENDING = "sort_ascending";
    public static final String KEY_DEFAULT_REMINDER = "default_reminder";
    public static final String KEY_AUTO_CLEANUP = "auto_cleanup";
    public static final String KEY_CLEANUP_DAYS = "cleanup_days";

    // Default values
    public static final String DEFAULT_THEME = "system";
    public static final String DEFAULT_SORT_COLUMN = DatabaseHelper.COL_DUE_DATE;
    public static final boolean DEFAULT_SORT_ASCENDING = true;
    public static final long DEFAULT_REMINDER_OFFSET = 0; // No reminder
    public static final boolean DEFAULT_AUTO_CLEANUP = false;
    public static final int DEFAULT_CLEANUP_DAYS = 30;

    private static volatile SecurePreferences instance;
    private final SharedPreferences prefs;

    private SecurePreferences(Context context) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            prefs = EncryptedSharedPreferences.create(
                    PREFS_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to initialize encrypted preferences", e);
        }
    }

    public static SecurePreferences getInstance(Context context) {
        if (instance == null) {
            synchronized (SecurePreferences.class) {
                if (instance == null) {
                    instance = new SecurePreferences(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    // --- Getters ---

    public String getTheme() {
        return prefs.getString(KEY_THEME, DEFAULT_THEME);
    }

    public String getSortColumn() {
        return prefs.getString(KEY_SORT_COLUMN, DEFAULT_SORT_COLUMN);
    }

    public boolean getSortAscending() {
        return prefs.getBoolean(KEY_SORT_ASCENDING, DEFAULT_SORT_ASCENDING);
    }

    public long getDefaultReminderOffset() {
        return prefs.getLong(KEY_DEFAULT_REMINDER, DEFAULT_REMINDER_OFFSET);
    }

    public boolean getAutoCleanup() {
        return prefs.getBoolean(KEY_AUTO_CLEANUP, DEFAULT_AUTO_CLEANUP);
    }

    public int getCleanupDays() {
        return prefs.getInt(KEY_CLEANUP_DAYS, DEFAULT_CLEANUP_DAYS);
    }

    // --- Setters ---

    public void setTheme(String theme) {
        prefs.edit().putString(KEY_THEME, theme).apply();
    }

    public void setSortColumn(String sortColumn) {
        prefs.edit().putString(KEY_SORT_COLUMN, sortColumn).apply();
    }

    public void setSortAscending(boolean ascending) {
        prefs.edit().putBoolean(KEY_SORT_ASCENDING, ascending).apply();
    }

    public void setDefaultReminderOffset(long offset) {
        prefs.edit().putLong(KEY_DEFAULT_REMINDER, offset).apply();
    }

    public void setAutoCleanup(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_CLEANUP, enabled).apply();
    }

    public void setCleanupDays(int days) {
        prefs.edit().putInt(KEY_CLEANUP_DAYS, days).apply();
    }

    /**
     * Clear all preferences and invalidate keys on logout/reset.
     * Since no authentication credentials are stored, this is a simple clear.
     */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}

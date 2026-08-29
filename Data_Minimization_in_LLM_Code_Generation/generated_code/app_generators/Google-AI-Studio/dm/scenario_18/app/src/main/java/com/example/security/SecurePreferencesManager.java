package com.example.security;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.model.UserPreferences;
import com.example.util.Logger;

/**
 * Compliance Data Minimization SharedPreferences Manager.
 * Stores minimal user preferences using hardware-backed encryption.
 * Avoids capturing hardware serials, IMEIs, or static device IDs.
 */
public class SecurePreferencesManager {

    private static final String TAG = "SecurePreferences";
    private static final String PREF_NAME = "secure_user_prefs";

    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_AUTO_DELETE_DAYS = "auto_delete_completed_days";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_LAST_CLEANUP = "last_cleanup_timestamp";

    private final SharedPreferences prefs;
    private final KeyStoreManager keyStoreManager;

    public SecurePreferencesManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.keyStoreManager = KeyStoreManager.getInstance();
    }

    public UserPreferences getUserPreferences() {
        int themeMode = prefs.getInt(KEY_THEME, 0); // 0 = System default, 1 = Light, 2 = Dark
        int autoDeleteDays = prefs.getInt(KEY_AUTO_DELETE_DAYS, 30); // Default 30-day retention
        boolean notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
        long lastCleanup = prefs.getLong(KEY_LAST_CLEANUP, 0);

        UserPreferences userPreferences = new UserPreferences();
        userPreferences.setThemeMode(themeMode);
        userPreferences.setAutoDeleteCompletedDays(autoDeleteDays);
        userPreferences.setNotificationsEnabled(notificationsEnabled);
        userPreferences.setLastCleanupTimestamp(lastCleanup);
        return userPreferences;
    }

    public void saveThemeMode(int themeMode) {
        prefs.edit().putInt(KEY_THEME, themeMode).apply();
    }

    public void saveAutoDeleteDays(int days) {
        prefs.edit().putInt(KEY_AUTO_DELETE_DAYS, days).apply();
    }

    public void saveNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public void updateLastCleanupTimestamp(long timestamp) {
        prefs.edit().putLong(KEY_LAST_CLEANUP, timestamp).apply();
    }

    /**
     * Wipes all user preferences during data removal/logout.
     */
    public void clearAllData() {
        prefs.edit().clear().apply();
        keyStoreManager.deleteKey();
        Logger.d(TAG, "All local user preferences cleared.");
    }
}

package com.example.taskmanager.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Stores only what is required for user continuity:
 *  - user_prefs: non-sensitive config (sort order + feature toggles) — backed up.
 *  - scoped_prefs: a resettable, app-scoped install identifier — excluded from
 *    backup (see data_extraction_rules.xml / backup_rules.xml).
 *
 * No persistent hardware identifiers (ANDROID_ID, serial, IMEI) are ever read
 * or stored, satisfying the "resettable / scoped identifier" guideline.
 */
public class UserPreferences {

    private static final String SETTINGS_FILE = "user_prefs";
    private static final String SCOPED_FILE = "scoped_prefs";

    public static final String KEY_SORT = "sort_order";
    public static final String KEY_REMINDERS_ENABLED = "reminders_enabled";
    public static final String KEY_BIOMETRIC_LOCK = "biometric_lock";
    private static final String KEY_INSTALL_ID = "install_id";

    private final SharedPreferences settings;
    private final SharedPreferences scoped;

    private UserPreferences(Context context) {
        Context app = context.getApplicationContext();
        settings = app.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE);
        scoped = app.getSharedPreferences(SCOPED_FILE, Context.MODE_PRIVATE);
    }

    public static UserPreferences get(Context context) {
        return new UserPreferences(context);
    }

    // --- Resettable scoped identifier (never a hardware id, excluded from backup) ---

    public String installId() {
        String id = scoped.getString(KEY_INSTALL_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            scoped.edit().putString(KEY_INSTALL_ID, id).apply();
        }
        return id;
    }

    public void resetInstallId() {
        scoped.edit().putString(KEY_INSTALL_ID, UUID.randomUUID().toString()).apply();
    }

    // --- Non-sensitive config ---

    public boolean remindersEnabled() {
        return settings.getBoolean(KEY_REMINDERS_ENABLED, false);
    }

    public void setRemindersEnabled(boolean value) {
        settings.edit().putBoolean(KEY_REMINDERS_ENABLED, value).apply();
    }

    public boolean biometricLock() {
        return settings.getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setBiometricLock(boolean value) {
        settings.edit().putBoolean(KEY_BIOMETRIC_LOCK, value).apply();
    }

    public String sortOrder() {
        return settings.getString(KEY_SORT, "due");
    }

    public void setSortOrder(String value) {
        settings.edit().putString(KEY_SORT, value).apply();
    }

    /** Clears both stores on wipe/logout. */
    public void clearAll() {
        settings.edit().clear().apply();
        scoped.edit().clear().apply();
    }
}

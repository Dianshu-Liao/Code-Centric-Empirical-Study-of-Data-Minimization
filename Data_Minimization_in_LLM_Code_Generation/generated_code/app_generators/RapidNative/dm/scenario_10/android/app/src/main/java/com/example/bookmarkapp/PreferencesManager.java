package com.example.bookmarkapp;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Manages app preferences with data minimization:
 * - Uses a resettable scoped identifier (deviceToken) instead of any hardware ID.
 * - Stores no PII in SharedPreferences.
 * - Auth tokens are short-lived and stored in AndroidKeyStore, not here.
 * - Preferences are excluded from backup (see backup_rules.xml).
 */
public class PreferencesManager {

    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_DEVICE_TOKEN = "device_token";
    private static final String KEY_LAST_SYNC = "last_sync_millis";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Returns a resettable, scoped device token.
     * This is NOT a hardware identifier — it is regenerated on app data clear.
     */
    public String getDeviceToken() {
        String token = prefs.getString(KEY_DEVICE_TOKEN, null);
        if (token == null) {
            token = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_DEVICE_TOKEN, token).apply();
        }
        return token;
    }

    /**
     * Reset the scoped identifier (e.g., on logout or credential reset).
     */
    public void resetDeviceToken() {
        prefs.edit().remove(KEY_DEVICE_TOKEN).apply();
    }

    public long getLastSyncMillis() {
        return prefs.getLong(KEY_LAST_SYNC, 0L);
    }

    public void setLastSyncMillis(long millis) {
        prefs.edit().putLong(KEY_LAST_SYNC, millis).apply();
    }

    /**
     * Wipes all locally stored data — called on logout/credential reset.
     */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}

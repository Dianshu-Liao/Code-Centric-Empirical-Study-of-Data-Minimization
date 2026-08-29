package com.example.profilesync.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.example.profilesync.security.SecurePrefs;
import com.example.profilesync.util.Time;

public final class ProfileRepository {

    // Data minimization:
    // - Store only what is needed for user continuity: displayName + email.
    // - No tokens, no device identifiers, no extra attributes.
    // - Encrypted at rest using AndroidKeyStore-backed AES-GCM (see SecurePrefs).
    // - Time-based expiry to limit retention.
    private static final String PREFS_NAME = "profile_secure_prefs";

    private static final String K_DISPLAY_NAME = "display_name";
    private static final String K_EMAIL = "email";
    private static final String K_LAST_SYNC_MS = "last_sync_ms";
    private static final String K_SAVED_AT_MS = "saved_at_ms";

    // Retention policy: 30 days since last save.
    private static final long RETENTION_MS = 30L * 24L * 60L * 60L * 1000L;

    private final SharedPreferences prefs;
    private final SecurePrefs securePrefs;

    public ProfileRepository(Context context) {
        Context app = context.getApplicationContext();
        this.prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.securePrefs = new SecurePrefs(app, PREFS_NAME);
        enforceRetention();
    }

    public void saveProfile(Profile profile) {
        long now = Time.nowMs();
        securePrefs.putString(K_DISPLAY_NAME, profile.getDisplayName());
        securePrefs.putString(K_EMAIL, profile.getEmail());
        prefs.edit().putLong(K_SAVED_AT_MS, now).apply();
    }

    @Nullable
    public Profile getProfile() {
        enforceRetention();
        String dn = securePrefs.getString(K_DISPLAY_NAME, null);
        String em = securePrefs.getString(K_EMAIL, null);
        if (dn == null || em == null) return null;
        return new Profile(dn, em);
    }

    public void markSyncedNow() {
        prefs.edit().putLong(K_LAST_SYNC_MS, Time.nowMs()).apply();
    }

    public void clearAll() {
        // Clear both encrypted and plaintext metadata.
        securePrefs.remove(K_DISPLAY_NAME);
        securePrefs.remove(K_EMAIL);
        prefs.edit()
                .remove(K_LAST_SYNC_MS)
                .remove(K_SAVED_AT_MS)
                .apply();
    }

    private void enforceRetention() {
        long savedAt = prefs.getLong(K_SAVED_AT_MS, 0L);
        if (savedAt <= 0L) return;

        long age = Time.nowMs() - savedAt;
        if (age > RETENTION_MS) {
            clearAll();
        }
    }
}

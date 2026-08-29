package com.example.localautosignin;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Stores the minimum data needed for auto sign-in:
 * - email (identifier for UI continuity)
 * - session timestamp (for expiry)
 *
 * Does NOT store passwords.
 */
public final class CredentialStore {

    private static final String PREFS_NAME = "cred_store_v1";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_SAVED_AT_MS = "saved_at_ms";

    // Time-based expiry for locally stored sensitive data (7 days).
    private static final long SESSION_TTL_MS = 7L * 24L * 60L * 60L * 1000L;

    private final android.content.SharedPreferences prefs;

    public CredentialStore(Context context) {
        this.prefs = createEncryptedPrefs(context.getApplicationContext());
    }

    public void saveSession(String email) {
        long now = System.currentTimeMillis();
        prefs.edit()
                .putString(KEY_EMAIL, email)
                .putLong(KEY_SAVED_AT_MS, now)
                .apply();
    }

    public void clearSession() {
        prefs.edit()
                .remove(KEY_EMAIL)
                .remove(KEY_SAVED_AT_MS)
                .apply();
    }

    @Nullable
    public Session getValidSession() {
        String email = prefs.getString(KEY_EMAIL, null);
        long savedAt = prefs.getLong(KEY_SAVED_AT_MS, 0L);

        if (email == null || savedAt <= 0L) return null;

        long now = System.currentTimeMillis();
        if (now - savedAt > SESSION_TTL_MS) {
            // Expired: cleanup.
            clearSession();
            return null;
        }
        return new Session(email, savedAt);
    }

    private android.content.SharedPreferences createEncryptedPrefs(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // Fail closed: if encrypted storage cannot be created, use a private in-memory fallback
            // by returning a normal private SharedPreferences but without storing anything.
            // To keep behavior safe, we return a wrapper that discards writes.
            return new NoopSharedPreferences();
        }
    }
}

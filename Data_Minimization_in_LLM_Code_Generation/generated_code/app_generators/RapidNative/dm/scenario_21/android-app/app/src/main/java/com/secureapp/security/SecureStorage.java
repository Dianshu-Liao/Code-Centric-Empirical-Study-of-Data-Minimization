package com.secureapp.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.secureapp.util.Logger;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Encrypted key-value storage backed by AndroidKeyStore.
 *
 * Uses EncryptedSharedPreferences with AES-256-GCM under the hood.
 * Stores only session tokens and short-lived authentication material —
 * no PII, no device identifiers, no raw passwords.
 */
public class SecureStorage {

    private static final String PREFS_NAME = "encrypted_session_prefs";

    private final SharedPreferences prefs;

    public SecureStorage(Context context) throws GeneralSecurityException, IOException {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();

        this.prefs = EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    // --- Token management (scoped, time-limited) ---

    public void saveAccessToken(String token) {
        prefs.edit().putString("access_token", token).apply();
        Logger.debug("Access token stored in encrypted prefs");
    }

    public String getAccessToken() {
        return prefs.getString("access_token", null);
    }

    public void saveRefreshToken(String token) {
        prefs.edit().putString("refresh_token", token).apply();
        Logger.debug("Refresh token stored in encrypted prefs");
    }

    public String getRefreshToken() {
        return prefs.getString("refresh_token", null);
    }

    // --- Session state ---

    public void saveSessionId(String sessionId) {
        prefs.edit().putString("session_id", sessionId).apply();
    }

    public String getSessionId() {
        return prefs.getString("session_id", null);
    }

    public void saveSessionExpiry(long expiryTimestampMillis) {
        prefs.edit().putLong("session_expiry", expiryTimestampMillis).apply();
    }

    public long getSessionExpiry() {
        return prefs.getLong("session_expiry", 0L);
    }

    public boolean isSessionExpired() {
        long expiry = getSessionExpiry();
        return expiry == 0L || System.currentTimeMillis() > expiry;
    }

    // --- Cleanup on logout / credential reset ---

    public void clearAll() {
        prefs.edit().clear().apply();
        Logger.debug("Encrypted session prefs cleared");
    }
}

package com.example.profilesync.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * EncryptedSharedPreferences wrapper.
 * Stores only scoped session tokens — no passwords, no raw credentials.
 * Keys are narrowly scoped and removed on logout/credential reset.
 */
public class SecurePreferences {

    private static final String PREFS_NAME = "profile_sync_secure_prefs";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_TOKEN_EXPIRY = "token_expiry";

    private static volatile SecurePreferences INSTANCE;
    private final SharedPreferences prefs;

    private SecurePreferences(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to initialize EncryptedSharedPreferences", e);
        }
    }

    public static SecurePreferences getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (SecurePreferences.class) {
                if (INSTANCE == null) {
                    INSTANCE = new SecurePreferences(context.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    // --- Auth token (short-lived / task-scoped) ---

    public void saveAuthToken(String token, long expiryTimeMs) {
        prefs.edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putLong(KEY_TOKEN_EXPIRY, expiryTimeMs)
                .apply();
    }

    public String getAuthToken() {
        long expiry = prefs.getLong(KEY_TOKEN_EXPIRY, 0);
        if (System.currentTimeMillis() > expiry) {
            return null; // Token expired
        }
        return prefs.getString(KEY_AUTH_TOKEN, null);
    }

    // --- User id (resettable, scoped) ---

    public void saveUserId(String userId) {
        prefs.edit().putString(KEY_USER_ID, userId).apply();
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    // --- Cleanup on logout / credential reset ---

    public void clearAll() {
        prefs.edit().clear().apply();
    }

    // --- Selective clear for token-only invalidation ---

    public void clearToken() {
        prefs.edit()
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_TOKEN_EXPIRY)
                .apply();
    }
}

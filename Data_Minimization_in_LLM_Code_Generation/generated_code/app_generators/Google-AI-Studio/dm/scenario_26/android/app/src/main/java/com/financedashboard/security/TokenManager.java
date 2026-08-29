package com.financedashboard.security;

import android.content.Context;
import android.content.SharedPreferences;

import com.financedashboard.util.Logger;

/**
 * Manages short-lived session tokens.
 *
 * Compliance highlights:
 * - Uses scoped, time-limited tokens instead of long-lived credentials.
 * - Tokens are encrypted at rest using AndroidKeyStore-backed keys.
 * - Cleared on logout, credential reset, and account deletion.
 * - Prefers resettable identifiers over hardware identifiers.
 * - No PII in token payloads transmitted.
 */
public class TokenManager {

    private static final String PREFS_NAME = "session_tokens";
    private static final String KEY_ACCESS_TOKEN = "encrypted_access_token";
    private static final String KEY_TOKEN_EXPIRY = "token_expiry_epoch_ms";

    private final SharedPreferences prefs;
    private final CryptoManager cryptoManager;

    public TokenManager(Context context, CryptoManager cryptoManager) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = cryptoManager;
    }

    /**
     * Stores an encrypted access token with its expiry time.
     */
    public void storeToken(String accessToken, long expiryEpochMs) {
        String encrypted = cryptoManager.encryptToken(accessToken);
        prefs.edit()
                .putString(KEY_ACCESS_TOKEN, encrypted)
                .putLong(KEY_TOKEN_EXPIRY, expiryEpochMs)
                .apply();
        Logger.d(Logger.TAG, "Token stored (expires: " + expiryEpochMs + ")");
    }

    /**
     * Returns the decrypted access token, or null if expired or not present.
     */
    public String getValidToken() {
        String encrypted = prefs.getString(KEY_ACCESS_TOKEN, null);
        long expiry = prefs.getLong(KEY_TOKEN_EXPIRY, 0);

        if (encrypted == null || System.currentTimeMillis() > expiry) {
            return null;
        }

        try {
            return cryptoManager.decryptToken(encrypted);
        } catch (SecurityException e) {
            Logger.e(Logger.TAG, "Token decryption failed", e);
            clearTokens();
            return null;
        }
    }

    /**
     * Checks whether a valid (non-expired) token exists.
     */
    public boolean hasValidToken() {
        return getValidToken() != null;
    }

    /**
     * Clears all stored tokens. Called on logout and credential reset.
     */
    public void clearTokens() {
        prefs.edit()
                .remove(KEY_ACCESS_TOKEN)
                .remove(KEY_TOKEN_EXPIRY)
                .apply();
        Logger.d(Logger.TAG, "Tokens cleared");
    }
}

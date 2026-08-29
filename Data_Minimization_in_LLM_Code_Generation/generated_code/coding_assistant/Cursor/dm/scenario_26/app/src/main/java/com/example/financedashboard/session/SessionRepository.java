package com.example.financedashboard.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.financedashboard.security.CryptoManager;

import java.security.GeneralSecurityException;

public class SessionRepository {

    private static final String PREFS_NAME = "secure_session_store";
    private static final String KEY_ENCRYPTED_TOKEN = "encrypted_token";
    private static final String KEY_EXPIRES_AT = "expires_at";

    private final SharedPreferences preferences;
    private final CryptoManager cryptoManager;

    public SessionRepository(Context context, CryptoManager cryptoManager) {
        this.preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = cryptoManager;
    }

    public void createSession(String rawToken, long ttlMillis) throws GeneralSecurityException {
        long expiresAt = System.currentTimeMillis() + ttlMillis;
        String encryptedToken = cryptoManager.encryptForSession(rawToken);
        preferences.edit()
                .putString(KEY_ENCRYPTED_TOKEN, encryptedToken)
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .apply();
    }

    public boolean isSessionValid() {
        String encrypted = preferences.getString(KEY_ENCRYPTED_TOKEN, null);
        long expiresAt = preferences.getLong(KEY_EXPIRES_AT, 0L);
        return encrypted != null && System.currentTimeMillis() < expiresAt;
    }

    public String getTokenIfValid() throws GeneralSecurityException {
        if (!isSessionValid()) {
            clearSession();
            return null;
        }
        String encrypted = preferences.getString(KEY_ENCRYPTED_TOKEN, null);
        if (encrypted == null) {
            return null;
        }
        return cryptoManager.decryptForSession(encrypted);
    }

    public void clearSession() {
        preferences.edit().remove(KEY_ENCRYPTED_TOKEN).remove(KEY_EXPIRES_AT).apply();
    }
}

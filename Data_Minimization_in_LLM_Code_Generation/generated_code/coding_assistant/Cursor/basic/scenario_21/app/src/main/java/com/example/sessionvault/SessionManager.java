package com.example.sessionvault;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.GeneralSecurityException;

public class SessionManager {
    private static final String PREF_FILE = "secure_session_store";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ENCRYPTED_TOKEN = "encrypted_token";
    private static final String KEY_LOGIN_TIME = "login_time";
    private static final String KEY_EXPIRES_AT = "expires_at";

    private final SharedPreferences prefs;
    private final SecretCipher cipher;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        this.cipher = new SecretCipher();
    }

    public boolean saveSession(UserSession session) {
        try {
            String encryptedToken = cipher.encrypt(session.getAccessToken());
            return prefs.edit()
                    .putString(KEY_USERNAME, session.getUsername())
                    .putString(KEY_ENCRYPTED_TOKEN, encryptedToken)
                    .putLong(KEY_LOGIN_TIME, session.getLoginTimeMillis())
                    .putLong(KEY_EXPIRES_AT, session.getExpiresAtMillis())
                    .commit();
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    public UserSession getActiveSession() {
        String username = prefs.getString(KEY_USERNAME, null);
        String encryptedToken = prefs.getString(KEY_ENCRYPTED_TOKEN, null);
        long loginTime = prefs.getLong(KEY_LOGIN_TIME, -1L);
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, -1L);

        if (username == null || encryptedToken == null || loginTime <= 0 || expiresAt <= 0) {
            return null;
        }
        if (System.currentTimeMillis() >= expiresAt) {
            clearSession();
            return null;
        }

        try {
            String token = cipher.decrypt(encryptedToken);
            if (token == null || token.isEmpty()) {
                clearSession();
                return null;
            }
            return new UserSession(username, token, loginTime, expiresAt);
        } catch (GeneralSecurityException e) {
            clearSession();
            return null;
        }
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}

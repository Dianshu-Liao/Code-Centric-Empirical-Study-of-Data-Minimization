package com.example.secureautosignin.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.secureautosignin.security.CryptoManager;

public class CredentialRepository {
    private static final String PREFS_NAME = "secure_session_prefs";
    private static final String KEY_USERNAME = "enc_username";
    private static final String KEY_PASSWORD = "enc_password";
    private static final String KEY_CREATED_AT = "created_at";
    private static final long SESSION_TTL_MILLIS = 24L * 60L * 60L * 1000L;

    private final SharedPreferences prefs;
    private final CryptoManager cryptoManager;

    public CredentialRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = new CryptoManager();
    }

    public void saveCredentials(String username, String password) {
        String encryptedUsername = cryptoManager.encrypt(username);
        String encryptedPassword = cryptoManager.encrypt(password);
        prefs.edit()
                .putString(KEY_USERNAME, encryptedUsername)
                .putString(KEY_PASSWORD, encryptedPassword)
                .putLong(KEY_CREATED_AT, System.currentTimeMillis())
                .apply();
    }

    public boolean hasValidSession() {
        if (!prefs.contains(KEY_USERNAME) || !prefs.contains(KEY_PASSWORD)) {
            return false;
        }
        long createdAt = prefs.getLong(KEY_CREATED_AT, 0L);
        if (createdAt <= 0L || System.currentTimeMillis() - createdAt > SESSION_TTL_MILLIS) {
            clearAllSensitiveData();
            return false;
        }
        return true;
    }

    public String getUsername() {
        String encrypted = prefs.getString(KEY_USERNAME, null);
        if (encrypted == null) {
            return "";
        }
        return cryptoManager.decrypt(encrypted);
    }

    public String getPassword() {
        String encrypted = prefs.getString(KEY_PASSWORD, null);
        if (encrypted == null) {
            return "";
        }
        return cryptoManager.decrypt(encrypted);
    }

    public void clearAllSensitiveData() {
        prefs.edit().clear().apply();
        cryptoManager.deleteKey();
    }
}

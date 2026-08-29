package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * Repository responsible for managing encrypted user credentials and time-based session expiry.
 * Strictly adheres to data minimization and secure storage guidelines.
 */
public class SecureCredentialRepository {

    private static final String TAG = "SecureCredentialRepo";
    private static final String PREF_NAME = "secure_credentials_prefs";
    private static final String KEY_ENCRYPTED_USERNAME = "enc_username";
    private static final String KEY_ENCRYPTED_PASSWORD = "enc_password";
    private static final String KEY_TIMESTAMP = "session_timestamp";
    private static final String KEY_AUTO_LOGIN = "auto_login_enabled";

    // 24-hour time-based expiration policy for stored credentials
    public static final long SESSION_EXPIRY_MS = 24 * 60 * 60 * 1000L;

    private final SharedPreferences sharedPreferences;
    private final CryptoManager cryptoManager;

    public SecureCredentialRepository(Context context) {
        this.sharedPreferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = new CryptoManager();
    }

    /**
     * Encrypts and stores credentials locally with a timestamp for time-based expiry.
     */
    public boolean saveCredentials(String username, String password, boolean autoLogin) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return false;
        }

        String encUsername = cryptoManager.encrypt(username.trim());
        String encPassword = cryptoManager.encrypt(password);

        if (encUsername == null || encPassword == null) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to encrypt credentials for local storage");
            }
            return false;
        }

        long now = System.currentTimeMillis();

        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_ENCRYPTED_USERNAME, encUsername);
        editor.putString(KEY_ENCRYPTED_PASSWORD, encPassword);
        editor.putLong(KEY_TIMESTAMP, now);
        editor.putBoolean(KEY_AUTO_LOGIN, autoLogin);
        editor.apply();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Credentials successfully encrypted and saved locally with timestamp");
        }
        return true;
    }

    /**
     * Retrieves valid, non-expired credentials. Performs automatic cleanup if expired.
     */
    public CredentialSession getValidSession() {
        if (!sharedPreferences.contains(KEY_ENCRYPTED_USERNAME) || !sharedPreferences.contains(KEY_ENCRYPTED_PASSWORD)) {
            return null;
        }

        boolean autoLogin = sharedPreferences.getBoolean(KEY_AUTO_LOGIN, false);
        if (!autoLogin) {
            return null;
        }

        long timestamp = sharedPreferences.getLong(KEY_TIMESTAMP, 0L);
        long now = System.currentTimeMillis();

        // Enforce time-based expiry policy
        if (now - timestamp > SESSION_EXPIRY_MS) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Stored session expired. Triggering automated cleanup");
            }
            clearCredentials();
            return null;
        }

        String encUsername = sharedPreferences.getString(KEY_ENCRYPTED_USERNAME, null);
        String encPassword = sharedPreferences.getString(KEY_ENCRYPTED_PASSWORD, null);

        String username = cryptoManager.decrypt(encUsername);
        String password = cryptoManager.decrypt(encPassword);

        if (username == null || password == null) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to decrypt local credentials, cleaning state");
            }
            clearCredentials();
            return null;
        }

        return new CredentialSession(username, password, timestamp, true);
    }

    /**
     * Returns the remaining session lifetime in milliseconds.
     */
    public long getRemainingSessionTimeMs() {
        long timestamp = sharedPreferences.getLong(KEY_TIMESTAMP, 0L);
        long elapsed = System.currentTimeMillis() - timestamp;
        long remaining = SESSION_EXPIRY_MS - elapsed;
        return Math.max(0L, remaining);
    }

    /**
     * Systematically clears all stored credentials, tokens, and invalidates key material.
     */
    public void clearCredentials() {
        sharedPreferences.edit().clear().apply();
        cryptoManager.deleteKey();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Local credential storage and encryption keys wiped successfully");
        }
    }
}

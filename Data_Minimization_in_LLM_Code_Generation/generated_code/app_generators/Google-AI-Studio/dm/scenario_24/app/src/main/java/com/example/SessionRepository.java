package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Manages encrypted local session state and token expiration following data minimization.
 */
public class SessionRepository {

    private static final String TAG = "SessionRepository";
    private static final String PREF_NAME = "secure_biometric_prefs";
    private static final String KEY_ENCRYPTED_TOKEN = "encrypted_token";
    private static final String KEY_IV = "token_iv";
    private static final String KEY_TIMESTAMP = "token_timestamp";
    private static final String KEY_USERNAME = "username";

    // Default session validity duration (15 minutes in milliseconds)
    private static final long SESSION_TTL_MILLIS = 15 * 60 * 1000L;

    private final SharedPreferences preferences;

    public SessionRepository(@NonNull Context context) {
        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Stores encrypted token along with IV and creation timestamp.
     */
    public void saveSession(@NonNull String username, @NonNull byte[] encryptedToken, @NonNull byte[] iv) {
        String tokenBase64 = Base64.encodeToString(encryptedToken, Base64.NO_WRAP);
        String ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP);
        long currentTime = System.currentTimeMillis();

        preferences.edit()
                .putString(KEY_USERNAME, username)
                .putString(KEY_ENCRYPTED_TOKEN, tokenBase64)
                .putString(KEY_IV, ivBase64)
                .putLong(KEY_TIMESTAMP, currentTime)
                .apply();

        logDebug("Session securely stored with time-based TTL");
    }

    public boolean hasEnrolledSession() {
        return preferences.contains(KEY_ENCRYPTED_TOKEN) && preferences.contains(KEY_IV);
    }

    @Nullable
    public String getUsername() {
        return preferences.getString(KEY_USERNAME, null);
    }

    @Nullable
    public byte[] getEncryptedToken() {
        String tokenBase64 = preferences.getString(KEY_ENCRYPTED_TOKEN, null);
        if (tokenBase64 == null) return null;
        return Base64.decode(tokenBase64, Base64.NO_WRAP);
    }

    @Nullable
    public byte[] getIv() {
        String ivBase64 = preferences.getString(KEY_IV, null);
        if (ivBase64 == null) return null;
        return Base64.decode(ivBase64, Base64.NO_WRAP);
    }

    /**
     * Verifies if the stored session is still within its validity window.
     */
    public boolean isSessionValid() {
        long timestamp = preferences.getLong(KEY_TIMESTAMP, 0);
        if (timestamp == 0) return false;

        long elapsed = System.currentTimeMillis() - timestamp;
        boolean valid = elapsed >= 0 && elapsed <= SESSION_TTL_MILLIS;

        if (!valid) {
            logDebug("Session expired based on time retention policy. Triggering cleanup.");
            clearSession();
        }
        return valid;
    }

    public long getRemainingSessionTimeMillis() {
        long timestamp = preferences.getLong(KEY_TIMESTAMP, 0);
        if (timestamp == 0) return 0;

        long elapsed = System.currentTimeMillis() - timestamp;
        long remaining = SESSION_TTL_MILLIS - elapsed;
        return Math.max(0, remaining);
    }

    /**
     * Clears stored credentials and session data on logout or expiration.
     */
    public void clearSession() {
        preferences.edit().clear().apply();
        logDebug("All session data and cached credentials purged");
    }

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }
}

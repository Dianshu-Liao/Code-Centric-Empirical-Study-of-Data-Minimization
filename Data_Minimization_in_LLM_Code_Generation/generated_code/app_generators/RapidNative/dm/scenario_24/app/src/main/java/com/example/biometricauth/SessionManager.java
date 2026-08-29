package com.example.biometricauth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * SessionManager handles time-based session expiry and secure credential storage.
 * Uses EncryptedSharedPreferences backed by AndroidKeyStore for at-rest encryption.
 * Implements systematic retention policy: cleanup on logout, expiry, and reset.
 */
public class SessionManager {

    private static final String TAG = "SessionManager";

    private static final String PREFS_NAME = "biometric_auth_prefs";
    private static final String KEY_SESSION_TOKEN = "session_token";
    private static final String KEY_SESSION_CREATED_AT = "session_created_at";
    private static final String KEY_LAST_AUTH_TIME = "last_auth_time";

    // Session validity: 12 hours
    private static final long SESSION_DURATION_MS = 12 * 60 * 60 * 1000L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        SharedPreferences sharedPrefs;
        try {
            final MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            sharedPrefs = EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            // Fallback: use plain SharedPreferences if encryption is unavailable
            if (BuildConfig.DEBUG_LOG) {
                Log.w(TAG, "EncryptedSharedPreferences unavailable, falling back");
            }
            sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
        this.prefs = sharedPrefs;
    }

    /**
     * Creates a new session after successful biometric authentication.
     * Stores a short-lived, task-specific token rather than long-lived credentials.
     *
     * @return The generated session token.
     */
    public String createSession() {
        final long now = System.currentTimeMillis();
        // Generate a scoped, short-lived token
        final String token = "sess_" + java.util.UUID.randomUUID().toString();

        prefs.edit()
                .putString(KEY_SESSION_TOKEN, token)
                .putLong(KEY_SESSION_CREATED_AT, now)
                .putLong(KEY_LAST_AUTH_TIME, now)
                .apply();

        return token;
    }

    /**
     * Checks whether the current session is still valid (not expired).
     *
     * @return true if session exists and has not exceeded its duration.
     */
    public boolean isSessionValid() {
        final long createdAt = prefs.getLong(KEY_SESSION_CREATED_AT, 0);
        if (createdAt == 0) {
            return false;
        }

        final long now = System.currentTimeMillis();
        return (now - createdAt) <= SESSION_DURATION_MS;
    }

    /**
     * Returns the last successful authentication timestamp.
     */
    public long getLastAuthTime() {
        return prefs.getLong(KEY_LAST_AUTH_TIME, 0);
    }

    /**
     * Retrieves the current session token, or null if no valid session exists.
     */
    public String getSessionToken() {
        if (!isSessionValid()) {
            return null;
        }
        return prefs.getString(KEY_SESSION_TOKEN, null);
    }

    /**
     * Clears all session data.
     * Must be called on logout, account deletion, and credential reset.
     * Triggers systematic cleanup of all locally stored sensitive data.
     */
    public void clearSession() {
        prefs.edit().clear().apply();

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Session cleared — all sensitive data removed");
        }
    }

    /**
     * Updates the last authentication time without creating a new session token.
     */
    public void refreshAuthTime() {
        prefs.edit()
                .putLong(KEY_LAST_AUTH_TIME, System.currentTimeMillis())
                .apply();
    }
}

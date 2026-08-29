package com.securelogin.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Manages session state using EncryptedSharedPreferences backed by AndroidKeyStore.
 * Tokens are short-lived with time-based expiry. No credentials stored locally.
 */
public class SessionManager {

    private static final String PREF_FILE = "AuthPrefs";
    private static final String KEY_SESSION_TOKEN = "session_token";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_EXPIRY_MS = "session_expiry_ms";
    private static final String KEY_USER_DISPLAY = "user_display_name";

    // Session lifetime: 30 minutes
    private static final long SESSION_DURATION_MS = 30 * 60 * 1000L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            this.prefs = EncryptedSharedPreferences.create(
                    context,
                    PREF_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to initialize encrypted storage", e);
        }
    }

    /**
     * Creates a new session with a scoped, short-lived token.
     */
    public void createSession(String email, String displayName) {
        String token = generateSessionToken(email);
        long expiry = System.currentTimeMillis() + SESSION_DURATION_MS;

        prefs.edit()
                .putString(KEY_SESSION_TOKEN, token)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_DISPLAY, displayName)
                .putLong(KEY_EXPIRY_MS, expiry)
                .apply();
    }

    /**
     * Validates whether the current session is active and unexpired.
     */
    public boolean isSessionValid() {
        String token = prefs.getString(KEY_SESSION_TOKEN, null);
        long expiry = prefs.getLong(KEY_EXPIRY_MS, 0);
        return token != null && System.currentTimeMillis() < expiry;
    }

    /**
     * Retrieves the stored user email (non-sensitive metadata).
     */
    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    /**
     * Retrieves the display name.
     */
    public String getUserDisplayName() {
        return prefs.getString(KEY_USER_DISPLAY, "");
    }

    /**
     * Destroys the session: invalidates token and clears all stored state.
     * Called on logout, account deletion, and credential reset.
     */
    public void destroySession() {
        prefs.edit().clear().apply();
    }

    /**
     * Refreshes the session expiry without generating a new token.
     */
    public void extendSession() {
        if (isSessionValid()) {
            prefs.edit()
                    .putLong(KEY_EXPIRY_MS, System.currentTimeMillis() + SESSION_DURATION_MS)
                    .apply();
        }
    }

    /**
     * Generates a scoped session token. In production, this would be server-issued.
     * This local implementation uses a hash-derived token for the demo.
     */
    private String generateSessionToken(String email) {
        // NOT a real cryptographic token — production should use server-issued JWT
        // This is a local demo token bound to the session scope only
        long timestamp = System.currentTimeMillis();
        String raw = email + ":" + timestamp + ":" + android.os.Build.MODEL;
        // Simple hash-derived token — never a persistent hardware identifier
        return Integer.toHexString(raw.hashCode())
                + Long.toHexString(timestamp);
    }
}

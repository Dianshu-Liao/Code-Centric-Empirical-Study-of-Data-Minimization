package com.securelogin;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.security.SecureRandom;

/**
 * Manages short-lived session tokens for automatic sign-in.
 *
 * Data minimization compliance:
 * - Uses short-lived, randomly generated tokens (not persistent hardware IDs).
 * - Tokens expire after a configurable duration.
 * - Tokens are invalidated on logout, account deletion, and credential reset.
 * - Excluded from backups via backup_rules.xml.
 * - No PII stored in session state.
 */
public class SessionManager {

    private static final String TAG = "SessionManager";
    private static final String PREFS_NAME = "com.securelogin.session_prefs";
    private static final String KEY_SESSION_TOKEN = "session_token";
    private static final String KEY_SESSION_CREATED = "session_created_millis";
    private static final String KEY_LOGGED_IN_USER = "logged_in_user";

    // Session token expires after 24 hours
    private static final long SESSION_EXPIRY_MILLIS = 24 * 60 * 60 * 1000L;

    private final SharedPreferences prefs;
    private final SecureRandom secureRandom;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.secureRandom = new SecureRandom();
    }

    /**
     * Creates a new session after successful authentication.
     * Generates a fresh cryptographically random session token.
     *
     * @param username The authenticated username (stored for UI display only).
     */
    public void createSession(String username) {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);

        // Convert to hex string for storage
        StringBuilder sb = new StringBuilder();
        for (byte b : tokenBytes) {
            sb.append(String.format("%02x", b));
        }
        String sessionToken = sb.toString();

        prefs.edit()
                .putString(KEY_SESSION_TOKEN, sessionToken)
                .putLong(KEY_SESSION_CREATED, System.currentTimeMillis())
                .putString(KEY_LOGGED_IN_USER, username)
                .apply();

        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Session created for user");
        }
    }

    /**
     * Validates whether an active, non-expired session exists.
     *
     * @return true if the user has a valid session (can auto-sign-in).
     */
    public boolean hasValidSession() {
        String token = prefs.getString(KEY_SESSION_TOKEN, null);
        long created = prefs.getLong(KEY_SESSION_CREATED, 0);

        if (token == null || created == 0) {
            return false;
        }

        if (System.currentTimeMillis() - created > SESSION_EXPIRY_MILLIS) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.INFO)) {
                Log.i(TAG, "Session expired, clearing");
            }
            clearSession();
            return false;
        }

        return true;
    }

    /**
     * Returns the username of the currently logged-in user, or null.
     */
    public String getLoggedInUsername() {
        if (!hasValidSession()) return null;
        return prefs.getString(KEY_LOGGED_IN_USER, null);
    }

    /**
     * Clears the current session.
     * Called on logout, credential reset, or session expiry.
     */
    public void clearSession() {
        prefs.edit()
                .remove(KEY_SESSION_TOKEN)
                .remove(KEY_SESSION_CREATED)
                .remove(KEY_LOGGED_IN_USER)
                .apply();
        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Session cleared");
        }
    }

    /**
     * Performs full cleanup: clears session AND stored credentials AND crypto keys.
     * Called on logout or account deletion.
     */
    public void fullCleanup(Context context) {
        clearSession();
        CredentialsManager credentialsManager = new CredentialsManager(context);
        credentialsManager.clearCredentials();
        CryptoHelper.deleteKey();
        DatabaseHelper databaseHelper = new DatabaseHelper(context);
        databaseHelper.clearAllUserData();
        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Full cleanup completed");
        }
    }
}

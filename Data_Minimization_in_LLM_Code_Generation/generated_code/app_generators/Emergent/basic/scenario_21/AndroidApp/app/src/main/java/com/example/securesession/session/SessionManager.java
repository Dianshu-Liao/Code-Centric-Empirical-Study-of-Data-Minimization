package com.example.securesession.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.securesession.security.CryptoManager;
import com.example.securesession.security.TokenGenerator;

/**
 * Manages the local authenticated session.
 *
 * <p>The session token and its metadata are stored in an Android Keystore-backed
 * EncryptedSharedPreferences file, so the sensitive token is encrypted at rest.
 * Sessions carry an absolute expiry; expired sessions are treated as invalid and
 * cleared. This class is a process-wide singleton.
 */
public final class SessionManager {

    private static final String STORE_NAME = "secure_session_store";

    private static final String KEY_TOKEN = "session_token";
    private static final String KEY_USERNAME = "session_username";
    private static final String KEY_EXPIRES_AT = "session_expires_at";

    // 24-hour session lifetime.
    private static final long SESSION_TTL_MILLIS = 24L * 60L * 60L * 1000L;

    private static volatile SessionManager instance;

    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        this.prefs = CryptoManager.openEncrypted(context, STORE_NAME);
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    /**
     * Starts a new authenticated session for {@code username} and returns the
     * freshly generated (encrypted-at-rest) token.
     */
    public String startSession(String username) {
        String token = TokenGenerator.newToken();
        long expiresAt = System.currentTimeMillis() + SESSION_TTL_MILLIS;

        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USERNAME, username)
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .apply();
        return token;
    }

    /** True only if a token exists and has not expired. */
    public boolean hasValidSession() {
        String token = prefs.getString(KEY_TOKEN, null);
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        return token != null && System.currentTimeMillis() < expiresAt;
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    /** Removes all session data (logout). */
    public void clearSession() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USERNAME)
                .remove(KEY_EXPIRES_AT)
                .apply();
    }
}

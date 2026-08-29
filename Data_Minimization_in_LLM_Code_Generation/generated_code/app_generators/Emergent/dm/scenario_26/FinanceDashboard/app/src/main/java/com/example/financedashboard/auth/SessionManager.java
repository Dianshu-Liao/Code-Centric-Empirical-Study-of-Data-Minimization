package com.example.financedashboard.auth;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.financedashboard.crypto.CryptoManager;
import com.example.financedashboard.util.SecureLog;

/**
 * Manages short-lived session state.
 * Data minimization / retention:
 * - Stores only an encrypted, short-lived session token plus its expiry timestamp.
 * - Enforces time-based expiry; expired sessions are treated as logged-out and wiped.
 * - session_prefs is excluded from backups (see data_extraction_rules.xml).
 * - {@link #clear()} runs on logout / account deletion / credential reset.
 */
public class SessionManager {

    private static final String TAG = "SessionManager";
    private static final String PREFS = "session_prefs";
    private static final String KEY_TOKEN = "enc_session_token";
    private static final String KEY_EXPIRES_AT = "session_expires_at";

    // Short-lived, task-specific session window (15 minutes).
    private static final long SESSION_TTL_MS = 15 * 60 * 1000L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void startSession(String token) {
        try {
            String encrypted = CryptoManager.encrypt(token);
            long expiresAt = System.currentTimeMillis() + SESSION_TTL_MS;
            prefs.edit()
                    .putString(KEY_TOKEN, encrypted)
                    .putLong(KEY_EXPIRES_AT, expiresAt)
                    .apply();
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to start session");
        }
    }

    public boolean isSessionValid() {
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (expiresAt == 0L) {
            return false;
        }
        if (System.currentTimeMillis() > expiresAt) {
            // Expired: proactively wipe stale session data.
            clear();
            return false;
        }
        return prefs.contains(KEY_TOKEN);
    }

    public String getToken() {
        if (!isSessionValid()) {
            return null;
        }
        try {
            return CryptoManager.decrypt(prefs.getString(KEY_TOKEN, null));
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to read session");
            clear();
            return null;
        }
    }

    /** Wipe all session state (logout / reset). */
    public void clear() {
        prefs.edit().clear().apply();
    }
}

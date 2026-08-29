package com.example.securelogin.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Minimal, self-expiring session state.
 *
 * Data-minimization / retention guidelines applied:
 *  - Stores only a short-lived session expiry timestamp — no tokens, no email,
 *    no persistent or hardware identifier.
 *  - Enforces time-based expiry: a session older than {@link #SESSION_TTL_MS}
 *    is treated as invalid and cleared.
 *  - {@link #clear()} is called on logout / account deletion for cleanup.
 */
public final class SessionManager {

    private static final String PREFS = "session_prefs";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final long SESSION_TTL_MS = 15 * 60 * 1000L; // 15 minutes

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void startSession() {
        prefs.edit()
                .putLong(KEY_EXPIRES_AT, System.currentTimeMillis() + SESSION_TTL_MS)
                .apply();
    }

    /** Returns true only if a session exists and has not expired. */
    public boolean isSessionValid() {
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (expiresAt == 0L) {
            return false;
        }
        if (System.currentTimeMillis() >= expiresAt) {
            clear();
            return false;
        }
        return true;
    }

    public void clear() {
        prefs.edit().remove(KEY_EXPIRES_AT).apply();
    }
}

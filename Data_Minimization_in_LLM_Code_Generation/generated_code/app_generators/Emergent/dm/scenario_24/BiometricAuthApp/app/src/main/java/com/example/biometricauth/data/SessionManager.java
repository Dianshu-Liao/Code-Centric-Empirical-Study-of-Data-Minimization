package com.example.biometricauth.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Tracks an authenticated session with a hard, time-based expiry.
 *
 * Compliance choices:
 * <ul>
 *   <li>Sessions expire automatically ({@link #SESSION_VALIDITY_MS}); expired state is
 *       treated as logged out and cleaned up on read.</li>
 *   <li>Stores only a non-sensitive expiry timestamp, no token or PII.</li>
 *   <li>{@link #clear()} is invoked on logout, account deletion and credential reset.</li>
 * </ul>
 */
public final class SessionManager {

    private static final String PREFS_NAME = "session_state";
    private static final String KEY_EXPIRES_AT = "expires_at";

    // Local session lifetime: 15 minutes.
    private static final long SESSION_VALIDITY_MS = 15L * 60L * 1000L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void startSession() {
        long expiresAt = System.currentTimeMillis() + SESSION_VALIDITY_MS;
        prefs.edit().putLong(KEY_EXPIRES_AT, expiresAt).apply();
    }

    public boolean isSessionValid() {
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (expiresAt == 0L) {
            return false;
        }
        if (System.currentTimeMillis() >= expiresAt) {
            // Expired: proactively clear stale state instead of leaving it on disk.
            clear();
            return false;
        }
        return true;
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}

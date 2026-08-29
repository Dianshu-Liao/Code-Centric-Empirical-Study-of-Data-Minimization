package com.example.biometricpayment.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Minimal session state store.
 *
 * DATA MINIMIZATION:
 *  - Holds only a short-lived, task-scoped authorization marker (a timestamp),
 *    NOT a long-lived credential or token and NOT any device identifier.
 *  - Backed up? No — session_state.xml is excluded in backup_rules.xml and
 *    data_extraction_rules.xml.
 *  - clear() wipes session state on logout / credential reset.
 */
public final class SessionStore {

    private static final String PREFS = "session_state";
    private static final String KEY_LAST_AUTH_AT = "last_auth_at";

    /** Authorization marker is valid for only 5 minutes (task-specific scope). */
    public static final long SESSION_TTL_MS = 5L * 60L * 1000L;

    private final SharedPreferences prefs;

    public SessionStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void markAuthorizedNow() {
        prefs.edit().putLong(KEY_LAST_AUTH_AT, System.currentTimeMillis()).apply();
    }

    public boolean isSessionValid() {
        long last = prefs.getLong(KEY_LAST_AUTH_AT, 0L);
        return last > 0L && (System.currentTimeMillis() - last) < SESSION_TTL_MS;
    }

    /** Cleanup on logout / account deletion / credential reset. */
    public void clear() {
        prefs.edit().clear().apply();
    }
}

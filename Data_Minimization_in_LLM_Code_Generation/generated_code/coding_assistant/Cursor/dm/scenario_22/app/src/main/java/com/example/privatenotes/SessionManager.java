package com.example.privatenotes;

import android.content.Context;
import android.content.SharedPreferences;

final class SessionManager {

    private static final String SESSION_PREFS = "auth_session";
    private static final String KEY_VALID_UNTIL = "valid_until";
    private static final long SESSION_TTL_MILLIS = 5 * 60 * 1000L;

    private final SharedPreferences prefs;

    SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE);
    }

    void markAuthenticated(long nowEpochMillis) {
        prefs.edit().putLong(KEY_VALID_UNTIL, nowEpochMillis + SESSION_TTL_MILLIS).apply();
    }

    boolean isSessionValid(long nowEpochMillis) {
        long validUntil = prefs.getLong(KEY_VALID_UNTIL, 0L);
        return nowEpochMillis < validUntil;
    }

    void clear() {
        prefs.edit().clear().apply();
    }
}

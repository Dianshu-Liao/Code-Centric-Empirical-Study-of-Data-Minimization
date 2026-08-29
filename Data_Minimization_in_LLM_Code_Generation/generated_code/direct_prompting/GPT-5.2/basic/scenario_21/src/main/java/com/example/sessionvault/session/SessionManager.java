package com.example.sessionvault.session;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {

    private static final String PREFS_NAME = "session_prefs";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_CREATED_AT = "created_at";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void createSession(String username) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putString(KEY_USERNAME, username)
                .putLong(KEY_CREATED_AT, System.currentTimeMillis())
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public long getCreatedAtMillis() {
        return prefs.getLong(KEY_CREATED_AT, 0L);
    }

    public void clearSession() {
        prefs.edit()
                .remove(KEY_LOGGED_IN)
                .remove(KEY_USERNAME)
                .remove(KEY_CREATED_AT)
                .apply();
    }
}

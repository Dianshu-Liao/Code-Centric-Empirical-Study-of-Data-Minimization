package com.example.financedashboard.session;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Stores and manages the currently authenticated session using
 * {@link SharedPreferences}. Keeps the logged-in user id, a generated
 * session token and the login timestamp so the app can restore state
 * across launches.
 */
public class SessionManager {

    private static final String PREF_NAME = "finance_session";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_SESSION_TOKEN = "session_token";
    private static final String KEY_LOGIN_TIME = "login_time";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** Creates a new session for the given user. */
    public void createSession(long userId, String username) {
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .putString(KEY_SESSION_TOKEN, UUID.randomUUID().toString())
                .putLong(KEY_LOGIN_TIME, System.currentTimeMillis())
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public String getSessionToken() {
        return prefs.getString(KEY_SESSION_TOKEN, null);
    }

    public long getLoginTime() {
        return prefs.getLong(KEY_LOGIN_TIME, 0L);
    }

    /** Clears all session data (logout). */
    public void logout() {
        prefs.edit().clear().apply();
    }
}

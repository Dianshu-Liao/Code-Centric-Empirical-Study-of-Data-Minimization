package com.example.financedashboard.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.financedashboard.model.SessionData;

import java.util.UUID;

public class SessionManager {
    private static final String PREF_NAME = "finance_session_pref";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_LOGIN_TS = "login_ts";
    private static final String KEY_ACTIVE = "active";

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public SessionData createSession(String userId) {
        String token = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();

        preferences.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_TOKEN, token)
                .putLong(KEY_LOGIN_TS, now)
                .putBoolean(KEY_ACTIVE, true)
                .apply();

        return new SessionData(userId, token, now, true);
    }

    public SessionData getSession() {
        String userId = preferences.getString(KEY_USER_ID, "");
        String token = preferences.getString(KEY_TOKEN, "");
        long ts = preferences.getLong(KEY_LOGIN_TS, 0L);
        boolean active = preferences.getBoolean(KEY_ACTIVE, false);
        return new SessionData(userId, token, ts, active);
    }

    public boolean isLoggedIn() {
        SessionData sessionData = getSession();
        return sessionData.isActive()
                && sessionData.getUserId() != null
                && !sessionData.getUserId().trim().isEmpty()
                && sessionData.getSessionToken() != null
                && !sessionData.getSessionToken().trim().isEmpty();
    }

    public void clearSession() {
        preferences.edit().clear().apply();
    }
}

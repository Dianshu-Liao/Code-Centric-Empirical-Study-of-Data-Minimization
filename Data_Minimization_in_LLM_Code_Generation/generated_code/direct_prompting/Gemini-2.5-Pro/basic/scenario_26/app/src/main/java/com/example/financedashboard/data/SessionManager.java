package com.example.financedashboard.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.financedashboard.model.Account;
import com.example.financedashboard.model.Session;

public class SessionManager {

    private static final String PREF_NAME = "FinanceDashboardPrefs";
    private static final int PRIVATE_MODE = 0;

    // Account Keys
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_BALANCE = "balance";

    // Session Keys
    private static final String KEY_SESSION_ID = "session_id";
    private static final String KEY_LOGIN_TIME = "login_time";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";

    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getSharedPreferences(PREF_NAME, PRIVATE_MODE);
        editor = pref.edit();
    }

    public void saveAccount(Account account) {
        editor.putString(KEY_USER_ID, account.getUserId());
        editor.putString(KEY_USER_NAME, account.getUserName());
        editor.putString(KEY_EMAIL, account.getEmail());
        editor.putFloat(KEY_BALANCE, (float) account.getAccountBalance());
        editor.commit();
    }

    public Account getAccount() {
        if (!isLoggedIn()) {
            return null;
        }
        String userId = pref.getString(KEY_USER_ID, null);
        String userName = pref.getString(KEY_USER_NAME, null);
        String email = pref.getString(KEY_EMAIL, null);
        double balance = pref.getFloat(KEY_BALANCE, 0.0f);
        return new Account(userId, userName, email, balance);
    }

    public void saveSession(Session session) {
        editor.putString(KEY_SESSION_ID, session.getSessionId());
        editor.putLong(KEY_LOGIN_TIME, session.getLoginTime());
        editor.putString(KEY_AUTH_TOKEN, session.getAuthToken());
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.commit();
    }

    public Session getSession() {
        if (!isLoggedIn()) {
            return null;
        }
        String sessionId = pref.getString(KEY_SESSION_ID, null);
        long loginTime = pref.getLong(KEY_LOGIN_TIME, 0);
        String authToken = pref.getString(KEY_AUTH_TOKEN, null);
        return new Session(sessionId, loginTime, authToken);
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void clearData() {
        editor.clear();
        editor.commit();
    }
}

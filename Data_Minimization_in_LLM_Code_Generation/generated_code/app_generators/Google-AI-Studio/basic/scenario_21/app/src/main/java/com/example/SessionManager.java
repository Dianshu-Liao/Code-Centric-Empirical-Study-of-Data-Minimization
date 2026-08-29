package com.example;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "UserSessionPrefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_LOGIN_TIME = "login_time";
    private static final String SECRET_AUTH_TOKEN_KEY = "auth_token_secret";
    private static final String SECRET_USER_PIN_KEY = "user_pin_secret";

    private static final long SESSION_TIMEOUT_MILLIS = 30 * 60 * 1000; // 30 minutes

    private SharedPreferences prefs;
    private SecureStorageManager secureStorage;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.secureStorage = new SecureStorageManager(context);
    }

    public boolean createSession(String username, String rawAuthToken, String sensitiveSecretPin) {
        String userId = "USER_" + Math.abs(username.hashCode());

        boolean tokenSaved = secureStorage.saveEncryptedSecret(SECRET_AUTH_TOKEN_KEY, rawAuthToken);
        boolean pinSaved = secureStorage.saveEncryptedSecret(SECRET_USER_PIN_KEY, sensitiveSecretPin);

        if (!tokenSaved || !pinSaved) {
            return false;
        }

        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_USERNAME, username)
                .putString(KEY_USER_ID, userId)
                .putLong(KEY_LOGIN_TIME, System.currentTimeMillis())
                .apply();

        return true;
    }

    public boolean isLoggedIn() {
        if (!prefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            return false;
        }

        long loginTime = prefs.getLong(KEY_LOGIN_TIME, 0);
        if (System.currentTimeMillis() - loginTime > SESSION_TIMEOUT_MILLIS) {
            clearSession();
            return false;
        }

        return true;
    }

    public UserSession getCurrentSession() {
        if (!isLoggedIn()) {
            return null;
        }

        String username = prefs.getString(KEY_USERNAME, "");
        String userId = prefs.getString(KEY_USER_ID, "");
        long loginTime = prefs.getLong(KEY_LOGIN_TIME, 0);
        String decryptedToken = secureStorage.getDecryptedSecret(SECRET_AUTH_TOKEN_KEY);

        return new UserSession(username, userId, decryptedToken, loginTime, SESSION_TIMEOUT_MILLIS);
    }

    public String getProtectedSecretPin() {
        return secureStorage.getDecryptedSecret(SECRET_USER_PIN_KEY);
    }

    public void refreshSessionTime() {
        if (isLoggedIn()) {
            prefs.edit().putLong(KEY_LOGIN_TIME, System.currentTimeMillis()).apply();
        }
    }

    public void clearSession() {
        prefs.edit().clear().apply();
        secureStorage.clearAllSecrets();
    }
}

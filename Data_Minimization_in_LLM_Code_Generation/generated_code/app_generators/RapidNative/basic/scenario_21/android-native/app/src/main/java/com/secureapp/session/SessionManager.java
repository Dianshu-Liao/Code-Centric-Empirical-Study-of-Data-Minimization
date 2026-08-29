package com.secureapp.session;

import android.content.Context;
import android.os.SystemClock;

import com.secureapp.model.User;
import com.secureapp.security.KeyStoreHelper;
import com.secureapp.security.SecureStorage;

import java.util.UUID;

public class SessionManager {

    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_LAST_LOGIN = "last_login";
    private static final String KEY_SESSION_EXPIRY = "session_expiry";
    private static final String KEY_SESSION_ID = "session_id";

    private static final long SESSION_TIMEOUT_MS = 30 * 60 * 1000; // 30 minutes

    private static volatile SessionManager instance;

    private final SecureStorage storage;
    private final Context appContext;

    private SessionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.storage = SecureStorage.getInstance(appContext);
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context);
                }
            }
        }
        return instance;
    }

    public void createSession(User user, String authToken, String refreshToken) {
        long now = System.currentTimeMillis();

        storage.putString(KEY_AUTH_TOKEN, encryptValue(authToken));
        storage.putString(KEY_REFRESH_TOKEN, encryptValue(refreshToken));
        storage.putString(KEY_USER_ID, user.getUserId());
        storage.putString(KEY_EMAIL, user.getEmail());
        storage.putString(KEY_DISPLAY_NAME, user.getDisplayName());
        storage.putLong(KEY_LAST_LOGIN, now);
        storage.putLong(KEY_SESSION_EXPIRY, now + SESSION_TIMEOUT_MS);
        storage.putString(KEY_SESSION_ID, UUID.randomUUID().toString());
        storage.putBoolean("is_logged_in", true);
    }

    public boolean isSessionValid() {
        if (!storage.getBoolean("is_logged_in", false)) {
            return false;
        }

        long expiry = storage.getLong(KEY_SESSION_EXPIRY, 0);
        if (System.currentTimeMillis() > expiry) {
            return false;
        }

        String token = getAuthToken();
        return token != null && !token.isEmpty();
    }

    public String getAuthToken() {
        String encrypted = storage.getString(KEY_AUTH_TOKEN);
        if (encrypted == null) return null;
        return decryptValue(encrypted);
    }

    public String getRefreshToken() {
        String encrypted = storage.getString(KEY_REFRESH_TOKEN);
        if (encrypted == null) return null;
        return decryptValue(encrypted);
    }

    public User getCurrentUser() {
        if (!isSessionValid()) return null;

        String userId = storage.getString(KEY_USER_ID);
        String email = storage.getString(KEY_EMAIL);
        String displayName = storage.getString(KEY_DISPLAY_NAME);
        long lastLogin = storage.getLong(KEY_LAST_LOGIN, 0);

        if (userId == null) return null;

        return new User(userId, email, displayName, lastLogin);
    }

    public void refreshSessionExpiry() {
        if (isSessionValid()) {
            storage.putLong(KEY_SESSION_EXPIRY, System.currentTimeMillis() + SESSION_TIMEOUT_MS);
        }
    }

    public void terminateSession() {
        storage.remove(KEY_AUTH_TOKEN);
        storage.remove(KEY_REFRESH_TOKEN);
        storage.remove(KEY_USER_ID);
        storage.remove(KEY_EMAIL);
        storage.remove(KEY_DISPLAY_NAME);
        storage.remove(KEY_LAST_LOGIN);
        storage.remove(KEY_SESSION_EXPIRY);
        storage.remove(KEY_SESSION_ID);
        storage.putBoolean("is_logged_in", false);
    }

    public String getSessionId() {
        return storage.getString(KEY_SESSION_ID);
    }

    public long getRemainingSessionTimeMs() {
        long expiry = storage.getLong(KEY_SESSION_EXPIRY, 0);
        return Math.max(0, expiry - System.currentTimeMillis());
    }

    private String encryptValue(String value) {
        try {
            return KeyStoreHelper.encryptToBase64(value);
        } catch (Exception e) {
            return value;
        }
    }

    private String decryptValue(String encrypted) {
        try {
            return KeyStoreHelper.decryptFromBase64(encrypted);
        } catch (Exception e) {
            return null;
        }
    }
}

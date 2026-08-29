package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Handles saving and retrieving user profile details and authentication tokens
 * on the local Android device for offline reuse.
 */
public class SessionManager {
    private static final String PREF_NAME = "app_offline_auth_session";
    private static final String KEY_USER_PROFILE = "key_user_profile_json";
    private static final String KEY_AUTH_TOKEN = "key_auth_token_json";
    private static final String KEY_IS_OFFLINE_MODE = "key_is_offline_mode";
    private static final String KEY_LAST_OFFLINE_REUSE = "key_last_offline_reuse";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Saves user profile and authentication token to device SharedPreferences.
     */
    public boolean saveSession(UserProfile profile, AuthToken token) {
        if (profile == null || token == null) {
            return false;
        }
        profile.setLastSyncedTimestamp(System.currentTimeMillis());
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_USER_PROFILE, profile.toJson());
        editor.putString(KEY_AUTH_TOKEN, token.toJson());
        editor.putLong(KEY_LAST_OFFLINE_REUSE, System.currentTimeMillis());
        return editor.commit();
    }

    /**
     * Saves or updates only the user profile details.
     */
    public boolean updateUserProfile(UserProfile profile) {
        if (profile == null) return false;
        profile.setLastSyncedTimestamp(System.currentTimeMillis());
        return prefs.edit().putString(KEY_USER_PROFILE, profile.toJson()).commit();
    }

    /**
     * Saves or updates only the authentication token.
     */
    public boolean updateAuthToken(AuthToken token) {
        if (token == null) return false;
        return prefs.edit().putString(KEY_AUTH_TOKEN, token.toJson()).commit();
    }

    /**
     * Retrieves saved user profile from device storage.
     */
    public UserProfile getUserProfile() {
        String json = prefs.getString(KEY_USER_PROFILE, null);
        return UserProfile.jsonToProfile(json);
    }

    /**
     * Retrieves saved authentication token from device storage.
     */
    public AuthToken getAuthToken() {
        String json = prefs.getString(KEY_AUTH_TOKEN, null);
        return AuthToken.jsonToToken(json);
    }

    /**
     * Checks if a user session exists on device.
     */
    public boolean hasActiveSession() {
        UserProfile profile = getUserProfile();
        AuthToken token = getAuthToken();
        return profile != null && token != null && !token.getAccessToken().isEmpty();
    }

    /**
     * Checks if saved token is valid for offline reuse.
     */
    public boolean isTokenValidForOfflineReuse() {
        AuthToken token = getAuthToken();
        if (token == null) return false;
        return token.isValidForOffline();
    }

    /**
     * Sets simulated offline mode state.
     */
    public void setOfflineMode(boolean offline) {
        prefs.edit().putBoolean(KEY_IS_OFFLINE_MODE, offline).apply();
    }

    /**
     * Returns true if offline mode is toggled on.
     */
    public boolean isOfflineMode() {
        return prefs.getBoolean(KEY_IS_OFFLINE_MODE, false);
    }

    /**
     * Records an offline reuse event timestamp.
     */
    public void recordOfflineReuseEvent() {
        prefs.edit().putLong(KEY_LAST_OFFLINE_REUSE, System.currentTimeMillis()).apply();
    }

    /**
     * Formats timestamp of last offline session restore.
     */
    public String getFormattedLastOfflineReuse() {
        long timestamp = prefs.getLong(KEY_LAST_OFFLINE_REUSE, 0);
        if (timestamp == 0) return "Never";
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Clears saved session (logout).
     */
    public boolean clearSession() {
        return prefs.edit()
                .remove(KEY_USER_PROFILE)
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_LAST_OFFLINE_REUSE)
                .commit();
    }
}

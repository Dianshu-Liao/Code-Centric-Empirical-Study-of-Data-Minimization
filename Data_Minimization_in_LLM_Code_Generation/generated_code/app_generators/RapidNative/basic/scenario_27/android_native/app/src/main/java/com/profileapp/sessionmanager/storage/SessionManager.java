package com.profileapp.sessionmanager.storage;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.profileapp.sessionmanager.models.AuthToken;
import com.profileapp.sessionmanager.models.UserProfile;

import java.io.IOException;
import java.lang.reflect.Type;
import java.security.GeneralSecurityException;

public class SessionManager {

    private static final String PREF_NAME = "profile_session_prefs";
    private static final String SECURE_PREF_NAME = "profile_secure_prefs";

    private static final String KEY_USER_PROFILE = "user_profile";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_LAST_SYNC_TIME = "last_sync_time";

    private static volatile SessionManager instance;

    private final SharedPreferences preferences;
    private final SharedPreferences securePreferences;
    private final Gson gson;

    private SessionManager(Context context) {
        this.gson = new Gson();

        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        SharedPreferences securePrefs = null;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            securePrefs = EncryptedSharedPreferences.create(
                    context,
                    SECURE_PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            securePrefs = context.getSharedPreferences(
                    SECURE_PREF_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        this.securePreferences = securePrefs;
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    // ── User Profile ──────────────────────────────────────────

    public void saveUserProfile(UserProfile profile) {
        if (profile != null) {
            profile.setUpdatedAt(System.currentTimeMillis());
            String json = gson.toJson(profile);
            preferences.edit().putString(KEY_USER_PROFILE, json).apply();
        }
    }

    public UserProfile getUserProfile() {
        String json = preferences.getString(KEY_USER_PROFILE, null);
        if (json == null) return null;
        try {
            Type type = new TypeToken<UserProfile>() {}.getType();
            return gson.fromJson(json, type);
        } catch (Exception e) {
            return null;
        }
    }

    public void clearUserProfile() {
        preferences.edit().remove(KEY_USER_PROFILE).apply();
    }

    // ── Auth Token (encrypted) ────────────────────────────────

    public void saveAuthToken(AuthToken token) {
        if (token != null) {
            String json = gson.toJson(token);
            securePreferences.edit().putString(KEY_AUTH_TOKEN, json).apply();
            preferences.edit().putBoolean(KEY_IS_LOGGED_IN, true).apply();
        }
    }

    public AuthToken getAuthToken() {
        String json = securePreferences.getString(KEY_AUTH_TOKEN, null);
        if (json == null) return null;
        try {
            Type type = new TypeToken<AuthToken>() {}.getType();
            return gson.fromJson(json, type);
        } catch (Exception e) {
            return null;
        }
    }

    public void clearAuthToken() {
        securePreferences.edit().remove(KEY_AUTH_TOKEN).apply();
        preferences.edit().putBoolean(KEY_IS_LOGGED_IN, false).apply();
    }

    // ── Session state ─────────────────────────────────────────

    public boolean isLoggedIn() {
        return preferences.getBoolean(KEY_IS_LOGGED_IN, false)
                && getAuthToken() != null
                && getUserProfile() != null;
    }

    public boolean isTokenValid() {
        AuthToken token = getAuthToken();
        return token != null && !token.isExpired();
    }

    public String getAccessToken() {
        AuthToken token = getAuthToken();
        if (token != null && !token.isExpired()) {
            return token.getAccessToken();
        }
        return null;
    }

    public String getBearerAuthHeader() {
        AuthToken token = getAuthToken();
        if (token != null && !token.isExpired()) {
            return token.getBearerToken();
        }
        return null;
    }

    // ── Sync tracking ─────────────────────────────────────────

    public void updateLastSyncTime() {
        preferences.edit().putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis()).apply();
    }

    public long getLastSyncTime() {
        return preferences.getLong(KEY_LAST_SYNC_TIME, 0);
    }

    // ── Full logout ───────────────────────────────────────────

    public void logout() {
        preferences.edit()
                .remove(KEY_USER_PROFILE)
                .remove(KEY_IS_LOGGED_IN)
                .remove(KEY_LAST_SYNC_TIME)
                .apply();
        securePreferences.edit()
                .remove(KEY_AUTH_TOKEN)
                .apply();
    }

    // ── Full session save (profile + token in one call) ───────

    public void saveSession(UserProfile profile, AuthToken token) {
        saveUserProfile(profile);
        saveAuthToken(token);
        updateLastSyncTime();
    }
}

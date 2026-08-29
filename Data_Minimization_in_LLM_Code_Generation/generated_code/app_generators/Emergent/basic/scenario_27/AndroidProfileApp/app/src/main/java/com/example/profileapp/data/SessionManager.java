package com.example.profileapp.data;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.profileapp.model.AuthToken;
import com.example.profileapp.model.UserProfile;
import com.google.gson.Gson;

/**
 * Single source of truth for the signed-in session. Serializes the
 * {@link UserProfile} and {@link AuthToken} to JSON and persists them through
 * the encrypted {@link SecureStore} so they can be reused offline after the
 * app is relaunched.
 */
public class SessionManager {

    private static final String KEY_PROFILE = "user_profile_json";
    private static final String KEY_TOKEN = "auth_token_json";
    private static final String KEY_LOGGED_IN = "is_logged_in";

    private static volatile SessionManager instance;

    private final SecureStore store;
    private final Gson gson;

    private SessionManager(Context context) {
        this.store = new SecureStore(context);
        this.gson = new Gson();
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

    /**
     * Persists a full session (profile + tokens) after a successful login.
     */
    public void saveSession(UserProfile profile, AuthToken token) {
        store.putString(KEY_PROFILE, gson.toJson(profile));
        store.putString(KEY_TOKEN, gson.toJson(token));
        store.putBoolean(KEY_LOGGED_IN, true);
    }

    public void updateProfile(UserProfile profile) {
        store.putString(KEY_PROFILE, gson.toJson(profile));
    }

    public void updateToken(AuthToken token) {
        store.putString(KEY_TOKEN, gson.toJson(token));
    }

    @Nullable
    public UserProfile getProfile() {
        String json = store.getString(KEY_PROFILE, null);
        if (json == null) {
            return null;
        }
        return gson.fromJson(json, UserProfile.class);
    }

    @Nullable
    public AuthToken getToken() {
        String json = store.getString(KEY_TOKEN, null);
        if (json == null) {
            return null;
        }
        return gson.fromJson(json, AuthToken.class);
    }

    /**
     * @return true when a session exists and its access token is still valid.
     */
    public boolean isLoggedIn() {
        if (!store.getBoolean(KEY_LOGGED_IN, false)) {
            return false;
        }
        AuthToken token = getToken();
        return token != null && !token.isExpired();
    }

    /**
     * Clears everything from encrypted storage on logout.
     */
    public void logout() {
        store.clear();
    }
}

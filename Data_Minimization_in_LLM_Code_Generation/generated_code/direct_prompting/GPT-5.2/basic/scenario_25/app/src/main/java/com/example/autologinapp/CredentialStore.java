package com.example.autologinapp;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

public class CredentialStore {

    private static final String PREFS_NAME = "credential_store";
    private static final String KEY_SAVED = "saved";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";

    private final SharedPreferences prefs;

    public CredentialStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void save(String username, String password) {
        prefs.edit()
                .putBoolean(KEY_SAVED, true)
                .putString(KEY_USERNAME, username)
                .putString(KEY_PASSWORD, password)
                .apply();
    }

    public boolean hasSavedCredentials() {
        return prefs.getBoolean(KEY_SAVED, false)
                && prefs.contains(KEY_USERNAME)
                && prefs.contains(KEY_PASSWORD);
    }

    @Nullable
    public Credentials getCredentials() {
        String u = prefs.getString(KEY_USERNAME, null);
        String p = prefs.getString(KEY_PASSWORD, null);
        if (u == null && p == null) return null;
        return new Credentials(u == null ? "" : u, p == null ? "" : p);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}

package com.example.apitokenapp;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

public class TokenStore {

    private static final String PREFS_NAME = "token_prefs";
    private static final String KEY_TOKEN = "api_token";

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    @Nullable
    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public void clearToken() {
        prefs.edit().remove(KEY_TOKEN).apply();
    }
}

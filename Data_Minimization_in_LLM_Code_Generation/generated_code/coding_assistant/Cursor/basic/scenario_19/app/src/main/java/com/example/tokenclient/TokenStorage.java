package com.example.tokenclient;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStorage {
    private static final String PREFS_NAME = "api_token_prefs";
    private static final String KEY_API_TOKEN = "key_api_token";

    private final SharedPreferences sharedPreferences;

    public TokenStorage(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        sharedPreferences.edit().putString(KEY_API_TOKEN, token).apply();
    }

    public String getToken() {
        return sharedPreferences.getString(KEY_API_TOKEN, "");
    }

    public void clearToken() {
        sharedPreferences.edit().remove(KEY_API_TOKEN).apply();
    }
}

package com.example.apitokenapp;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenManager {

    private static final String PREF_NAME = "ApiTokenPrefs";
    private static final String KEY_API_TOKEN = "api_token";

    private final SharedPreferences sharedPreferences;
    private final SharedPreferences.Editor editor;

    public TokenManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
    }

    public void saveToken(String token) {
        editor.putString(KEY_API_TOKEN, token);
        editor.apply();
    }

    public String getToken() {
        return sharedPreferences.getString(KEY_API_TOKEN, null);
    }

    public void clearToken() {
        editor.remove(KEY_API_TOKEN);
        editor.apply();
    }
}

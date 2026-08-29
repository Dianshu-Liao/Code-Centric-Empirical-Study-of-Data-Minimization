package com.example.tokenapp;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Securely stores and retrieves an API token using EncryptedSharedPreferences.
 */
public class TokenManager {

    private static final String PREFS_FILE = "token_prefs";
    private static final String KEY_API_TOKEN = "api_token";

    private final SharedPreferences prefs;

    public TokenManager(Context context) throws GeneralSecurityException, IOException {
        String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
        this.prefs = EncryptedSharedPreferences.create(
                PREFS_FILE,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    /**
     * Saves the API token locally with AES-256 encryption.
     */
    public void saveToken(String token) {
        prefs.edit().putString(KEY_API_TOKEN, token).apply();
    }

    /**
     * Retrieves the stored API token, or null if none exists.
     */
    public String getToken() {
        return prefs.getString(KEY_API_TOKEN, null);
    }

    /**
     * Returns true if a token is currently stored.
     */
    public boolean hasToken() {
        return prefs.contains(KEY_API_TOKEN);
    }

    /**
     * Removes the stored token.
     */
    public void clearToken() {
        prefs.edit().remove(KEY_API_TOKEN).apply();
    }
}

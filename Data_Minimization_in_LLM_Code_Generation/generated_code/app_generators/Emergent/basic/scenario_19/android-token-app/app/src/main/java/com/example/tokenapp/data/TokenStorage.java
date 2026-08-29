package com.example.tokenapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Persists the API token locally using EncryptedSharedPreferences so the value
 * is stored encrypted at rest on the device.
 */
public class TokenStorage {

    private static final String PREFS_FILE = "secure_token_prefs";
    private static final String KEY_API_TOKEN = "api_token";

    private final SharedPreferences prefs;

    public TokenStorage(Context context) {
        this.prefs = createEncryptedPrefs(context.getApplicationContext());
    }

    private SharedPreferences createEncryptedPrefs(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("Unable to initialize encrypted storage", e);
        }
    }

    /** Save the API token securely on the device. */
    public void saveToken(String token) {
        prefs.edit().putString(KEY_API_TOKEN, token).apply();
    }

    /** Returns the stored token, or null if none has been saved yet. */
    public String getToken() {
        return prefs.getString(KEY_API_TOKEN, null);
    }

    /** Whether a non-empty token is currently stored. */
    public boolean hasToken() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    /** Remove the stored token. */
    public void clearToken() {
        prefs.edit().remove(KEY_API_TOKEN).apply();
    }
}

package com.example.secureapitoken;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Handles secure storage of the API token.
 */
public class SecureTokenStorage {

    private static final String TAG = "SecureTokenStorage";
    private static final String PREF_FILE_NAME = "secure_api_token_prefs.xml";
    private static final String TOKEN_KEY = "api_auth_token";

    private final SharedPreferences sharedPreferences;

    /**
     * GUIDELINE: Use hardware-backed keystores (e.g., AndroidKeyStore) to prevent key material
     * from being exposed. EncryptedSharedPreferences uses AndroidKeyStore by default.
     * GUIDELINE: Encrypt sensitive data at rest, including cached tokens.
     */
    public SecureTokenStorage(Context context) {
        SharedPreferences prefs = null;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    context,
                    PREF_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES2GCM_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES2GCM_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // GUIDELINE: Guard log statements to suppress sensitive output in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Could not create EncryptedSharedPreferences", e);
            }
            // In a real app, handle this failure gracefully, e.g., by disabling features.
        }
        this.sharedPreferences = prefs;
    }

    /**
     * Saves the API token securely.
     * @param token The token to save.
     */
    public void saveToken(String token) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().putString(TOKEN_KEY, token).apply();
        }
    }

    /**
     * Retrieves the stored API token.
     * @return The stored token, or null if not found or if storage is unavailable.
     */
    public String getToken() {
        if (sharedPreferences != null) {
            return sharedPreferences.getString(TOKEN_KEY, null);
        }
        return null;
    }

    /**
     * GUIDELINE: Remove or invalidate keys when they are no longer needed.
     * This method provides a way to clear the stored token on user request (e.g., logout).
     */
    public void clearToken() {
        if (sharedPreferences != null) {
            sharedPreferences.edit().remove(TOKEN_KEY).apply();
        }
    }
}

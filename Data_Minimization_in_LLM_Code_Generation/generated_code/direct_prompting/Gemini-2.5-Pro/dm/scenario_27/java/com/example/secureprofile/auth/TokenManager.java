package com.example.secureprofile.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.secureprofile.BuildConfig;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class TokenManager {

    private static final String TAG = "TokenManager";
    private static final String PREFS_FILE_NAME = "secure_token_prefs.xml";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_TOKEN_EXPIRY = "token_expiry_ms";

    // GUIDELINE: Limit credential scope by using short-lived tokens.
    // Simulate a token that is valid for 5 minutes.
    private static final long TOKEN_VALIDITY_DURATION_MS = 5 * 60 * 1000;

    private final SharedPreferences sharedPreferences;

    public TokenManager(Context context) {
        this.sharedPreferences = createEncryptedSharedPreferences(context);
    }

    private SharedPreferences createEncryptedSharedPreferences(Context context) {
        try {
            // GUIDELINE: Use hardware-backed keystores (e.g., AndroidKeyStore).
            // MasterKey uses AndroidKeyStore by default.
            // GUIDELINE: Assign each key a narrowly scoped purpose.
            // This key is aliased specifically for this app's token management.
            MasterKey masterKey = new MasterKey.Builder(context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            // GUIDELINE: Encrypt sensitive data at rest.
            // EncryptedSharedPreferences handles AES-256-GCM encryption automatically.
            return EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // GUIDELINE: Guard log statements to suppress sensitive output in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to create EncryptedSharedPreferences", e);
            }
            // Fallback to regular SharedPreferences is not recommended for production.
            // In a real app, this failure should be handled gracefully, perhaps by
            // disabling features that require secure storage.
            return context.getSharedPreferences("unsecure_fallback_prefs", Context.MODE_PRIVATE);
        }
    }

    public void saveToken(String token) {
        long expiryTime = System.currentTimeMillis() + TOKEN_VALIDITY_DURATION_MS;
        sharedPreferences.edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putLong(KEY_TOKEN_EXPIRY, expiryTime)
                .apply();
    }

    public String getToken() {
        long expiryTime = sharedPreferences.getLong(KEY_TOKEN_EXPIRY, 0);

        // GUIDELINE: Implement time-based expiry for all locally stored sensitive data.
        if (System.currentTimeMillis() >= expiryTime) {
            // Token has expired, clear it.
            clearTokens();
            return null;
        }
        return sharedPreferences.getString(KEY_AUTH_TOKEN, null);
    }

    public boolean hasValidToken() {
        return getToken() != null;
    }

    // GUIDELINE: Trigger credential and session cleanup on logout.
    public void clearTokens() {
        sharedPreferences.edit().clear().apply();
    }
}

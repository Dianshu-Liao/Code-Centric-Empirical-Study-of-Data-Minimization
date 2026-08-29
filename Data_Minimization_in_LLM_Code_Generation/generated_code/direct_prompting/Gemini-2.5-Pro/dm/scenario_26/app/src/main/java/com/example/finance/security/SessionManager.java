package com.example.finance.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.finance.BuildConfig;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class SessionManager {
    private static final String TAG = "SessionManager";
    private static final String PREF_FILE_NAME = "finance_session_prefs";
    private static final String KEY_SESSION_TOKEN = "session_token";

    private final SharedPreferences sharedPreferences;

    public SessionManager(Context context) {
        SharedPreferences tempPrefs = null;
        try {
            // Data Minimization: Use EncryptedSharedPreferences to protect sensitive data at rest.
            // The master key is stored in the AndroidKeyStore, preventing extraction.
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            tempPrefs = EncryptedSharedPreferences.create(
                    context,
                    PREF_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES2GCM_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES2GCM_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // Data Minimization: Guard log statements.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Could not create EncryptedSharedPreferences", e);
            }
            // Fallback or error handling in a real app
        }
        sharedPreferences = tempPrefs;
    }

    public void saveSessionToken(String token) {
        if (sharedPreferences != null) {
            // Data Minimization: Limit credential scope by using short-lived or task-specific tokens.
            // Here we store the token securely.
            sharedPreferences.edit().putString(KEY_SESSION_TOKEN, token).apply();
        }
    }

    public String getSessionToken() {
        if (sharedPreferences != null) {
            return sharedPreferences.getString(KEY_SESSION_TOKEN, null);
        }
        return null;
    }

    public boolean isLoggedIn() {
        return getSessionToken() != null;
    }

    public void clearSession() {
        // Data Minimization: Trigger credential and session cleanup on logout.
        if (sharedPreferences != null) {
            sharedPreferences.edit().clear().apply();
        }
    }
}

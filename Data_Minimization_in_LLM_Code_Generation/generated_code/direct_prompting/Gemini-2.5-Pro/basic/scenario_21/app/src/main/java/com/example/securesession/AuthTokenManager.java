package com.example.securesession;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class AuthTokenManager {

    private static final String TAG = "AuthTokenManager";
    private static final String PREF_FILE_NAME = "secure_auth_prefs";
    private static final String KEY_AUTH_TOKEN = "auth_token";

    private static SharedPreferences getEncryptedSharedPreferences(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context,
                    PREF_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            Log.e(TAG, "Failed to create EncryptedSharedPreferences", e);
            // In a real app, handle this exception gracefully.
            // For this example, we'll return null and let the caller handle it.
            return null;
        }
    }

    public static void saveAuthToken(Context context, String token) {
        SharedPreferences prefs = getEncryptedSharedPreferences(context);
        if (prefs != null) {
            prefs.edit().putString(KEY_AUTH_TOKEN, token).apply();
        }
    }

    public static String getAuthToken(Context context) {
        SharedPreferences prefs = getEncryptedSharedPreferences(context);
        if (prefs != null) {
            return prefs.getString(KEY_AUTH_TOKEN, null);
        }
        return null;
    }

    public static void clearAuthToken(Context context) {
        SharedPreferences prefs = getEncryptedSharedPreferences(context);
        if (prefs != null) {
            prefs.edit().remove(KEY_AUTH_TOKEN).apply();
        }
    }
}

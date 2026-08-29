package com.example.secureautologin;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Manages storing, retrieving, and clearing user credentials securely.
 * This class adheres to security best practices by:
 * 1. Using EncryptedSharedPreferences to encrypt data at rest.
 * 2. Leveraging the AndroidKeyStore system for master key protection.
 * 3. Encapsulating all credential handling logic in one place.
 * 4. Avoiding logging of sensitive information in production builds.
 */
public class CredentialsManager {

    private static final String PREFERENCE_FILE_NAME = "secure_credentials.xml";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password"; // In a real app, this would be a token.
    private static final String TAG = "CredentialsManager";

    private final SharedPreferences sharedPreferences;

    public CredentialsManager(Context context) {
        SharedPreferences tempPrefs = null;
        try {
            // Create a master key for encryption.
            // The key is stored in the AndroidKeyStore, which is hardware-backed if available.
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            // Initialize EncryptedSharedPreferences.
            tempPrefs = EncryptedSharedPreferences.create(
                    context,
                    PREFERENCE_FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // Guard log statements to suppress output in production builds.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to create EncryptedSharedPreferences", e);
            }
            // In a real app, handle this failure gracefully, e.g., by disabling
            // the "Remember Me" feature or notifying the user.
        }
        sharedPreferences = tempPrefs;
    }

    /**
     * Saves user credentials securely.
     *
     * @param username The user's username.
     * @param password The user's password or authentication token.
     */
    public void saveCredentials(String username, String password) {
        if (sharedPreferences == null) return;
        sharedPreferences.edit()
                .putString(KEY_USERNAME, username)
                .putString(KEY_PASSWORD, password)
                .apply();
    }

    /**
     * Retrieves the saved username.
     *
     * @return The saved username, or null if not found or if an error occurred.
     */
    public String getUsername() {
        if (sharedPreferences == null) return null;
        return sharedPreferences.getString(KEY_USERNAME, null);
    }

    /**
     * Retrieves the saved password or token.
     *
     * @return The saved password/token, or null if not found or if an error occurred.
     */
    public String getPassword() {
        if (sharedPreferences == null) return null;
        return sharedPreferences.getString(KEY_PASSWORD, null);
    }

    /**
     * Clears all stored credentials.
     * This should be called on user logout or when credentials become invalid.
     */
    public void clearCredentials() {
        if (sharedPreferences == null) return;
        sharedPreferences.edit().clear().apply();
    }
}

package com.example.autologin;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Handles secure, local persistence of user login credentials.
 *
 * Credentials are stored using {@link EncryptedSharedPreferences} so that the
 * username and password are encrypted at rest, backed by a key held in the
 * Android Keystore. This is used to support automatic sign-in.
 */
public class CredentialStore {

    private static final String PREFS_FILE = "auto_login_prefs";
    private static final String KEY_USERNAME = "key_username";
    private static final String KEY_PASSWORD = "key_password";
    private static final String KEY_REMEMBER = "key_remember";

    private final SharedPreferences prefs;

    public CredentialStore(Context context) {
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
            // Fall back to standard prefs only if the secure store cannot be created.
            return context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE);
        }
    }

    /** Persists the credentials locally so the user can be signed in automatically. */
    public void saveCredentials(String username, String password) {
        prefs.edit()
                .putString(KEY_USERNAME, username)
                .putString(KEY_PASSWORD, password)
                .putBoolean(KEY_REMEMBER, true)
                .apply();
    }

    /** Returns true if credentials are stored and auto sign-in is enabled. */
    public boolean hasSavedCredentials() {
        return prefs.getBoolean(KEY_REMEMBER, false)
                && prefs.getString(KEY_USERNAME, null) != null
                && prefs.getString(KEY_PASSWORD, null) != null;
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public String getPassword() {
        return prefs.getString(KEY_PASSWORD, "");
    }

    /** Clears all stored credentials (used on logout). */
    public void clear() {
        prefs.edit().clear().apply();
    }
}

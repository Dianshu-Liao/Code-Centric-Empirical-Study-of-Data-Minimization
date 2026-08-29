package com.example.profileapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Thin wrapper around {@link EncryptedSharedPreferences}. All values written
 * through this class are encrypted at rest using a hardware-backed master key
 * (AndroidKeyStore) so auth tokens and profile data never touch disk in
 * plaintext.
 */
public class SecureStore {

    private static final String PREFS_FILE = "secure_profile_store";

    private final SharedPreferences prefs;

    public SecureStore(Context context) {
        this.prefs = createEncryptedPrefs(context.getApplicationContext());
    }

    private static SharedPreferences createEncryptedPrefs(Context context) {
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
            throw new IllegalStateException("Unable to initialise secure storage", e);
        }
    }

    public void putString(String key, String value) {
        prefs.edit().putString(key, value).apply();
    }

    public String getString(String key, String defaultValue) {
        return prefs.getString(key, defaultValue);
    }

    public void putBoolean(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return prefs.getBoolean(key, defaultValue);
    }

    public void remove(String key) {
        prefs.edit().remove(key).apply();
    }

    public boolean contains(String key) {
        return prefs.contains(key);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}

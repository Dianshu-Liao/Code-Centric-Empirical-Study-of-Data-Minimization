package com.example.secureprofile;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;

/**
 * SecureStorageManager – encrypted SharedPreferences wrapper.
 *
 * All sensitive data stored via this class is encrypted at rest using AES-256-GCM
 * with keys stored in the hardware-backed AndroidKeyStore.
 *
 * Each instance uses a narrowly scoped key alias to avoid key reuse across
 * different data categories.
 */
public class SecureStorageManager {

    private static final String TAG = "SecureStorageManager";

    private final SharedPreferences prefs;
    private final CryptoManager crypto;

    /**
     * @param context application context
     * @param prefsName SharedPreferences file name
     * @param keyAlias unique key alias for this storage scope
     */
    public SecureStorageManager(Context context, String prefsName, String keyAlias) {
        this.prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        this.crypto = new CryptoManager(keyAlias);
        this.crypto.generateKeyIfNeeded();
    }

    /**
     * Stores an encrypted string value.
     */
    public void put(String key, String value) {
        if (value == null) {
            remove(key);
            return;
        }
        String encrypted = crypto.encryptString(value);
        prefs.edit().putString(key, encrypted).apply();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stored encrypted value for key: " + key);
        }
    }

    /**
     * Retrieves and decrypts a string value. Returns null if not found.
     */
    public String get(String key) {
        String encrypted = prefs.getString(key, null);
        if (encrypted == null) {
            return null;
        }
        try {
            return crypto.decryptString(encrypted);
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to decrypt value for key: " + key, e);
            remove(key);
            return null;
        }
    }

    /**
     * Stores an encrypted long value.
     */
    public void putLong(String key, long value) {
        put(key, String.valueOf(value));
    }

    /**
     * Retrieves a decrypted long value.
     */
    public long getLong(String key, long defaultValue) {
        String value = get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid long value for key: " + key, e);
            return defaultValue;
        }
    }

    /**
     * Removes a stored value.
     */
    public void remove(String key) {
        prefs.edit().remove(key).apply();
    }

    /**
     * Clears all stored values and deletes the associated encryption key.
     */
    public void clearAll() {
        prefs.edit().clear().apply();
        crypto.deleteKey();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Cleared all secure storage and deleted encryption key");
        }
    }

    /**
     * Checks whether a key exists.
     */
    public boolean contains(String key) {
        return prefs.contains(key);
    }
}

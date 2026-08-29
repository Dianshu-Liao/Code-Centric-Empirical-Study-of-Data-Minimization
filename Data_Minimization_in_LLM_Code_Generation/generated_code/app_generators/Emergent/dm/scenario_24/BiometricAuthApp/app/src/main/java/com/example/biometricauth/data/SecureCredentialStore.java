package com.example.biometricauth.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

/**
 * Persists the encrypted session token and its GCM IV.
 *
 * Compliance choices:
 * <ul>
 *   <li>Only two fields are stored: cipher text and IV. No PII, username, password,
 *       or device identifier is ever written here.</li>
 *   <li>The token at rest is AES-256-GCM cipher text produced with an AndroidKeyStore
 *       key; the plaintext token never touches persistent storage.</li>
 *   <li>{@link #clear()} performs a full wipe of every field managed here and is called
 *       on logout, credential reset and key invalidation.</li>
 * </ul>
 */
public final class SecureCredentialStore {

    private static final String PREFS_NAME = "secure_credential_store";
    private static final String KEY_CIPHERTEXT = "enc_token";
    private static final String KEY_IV = "enc_iv";

    private final SharedPreferences prefs;

    public SecureCredentialStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean hasCredential() {
        return prefs.contains(KEY_CIPHERTEXT) && prefs.contains(KEY_IV);
    }

    public void save(byte[] cipherText, byte[] iv) {
        prefs.edit()
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply();
    }

    public byte[] getCipherText() {
        String value = prefs.getString(KEY_CIPHERTEXT, null);
        return value == null ? null : Base64.decode(value, Base64.NO_WRAP);
    }

    public byte[] getIv() {
        String value = prefs.getString(KEY_IV, null);
        return value == null ? null : Base64.decode(value, Base64.NO_WRAP);
    }

    /** Removes every persisted field. Part of the systematic retention/cleanup policy. */
    public void clear() {
        prefs.edit().clear().apply();
    }
}

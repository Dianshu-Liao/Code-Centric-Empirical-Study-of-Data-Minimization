package com.example.sessionvault.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

public final class SecretStore {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "sessionvault_auth_token_key";

    private static final String PREFS_NAME = "secret_prefs";
    private static final String KEY_TOKEN_CIPHERTEXT = "auth_token_ct";
    private static final String KEY_TOKEN_IV = "auth_token_iv";

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private final SharedPreferences prefs;

    public SecretStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureKeyExists();
    }

    public boolean hasAuthToken() {
        return prefs.contains(KEY_TOKEN_CIPHERTEXT) && prefs.contains(KEY_TOKEN_IV);
    }

    public void saveAuthToken(String token) {
        if (token == null) throw new IllegalArgumentException("token == null");
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));

            prefs.edit()
                    .putString(KEY_TOKEN_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString(KEY_TOKEN_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                    .apply();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt token", e);
        }
    }

    public String getAuthTokenOrNull() {
        if (!hasAuthToken()) return null;

        String ivB64 = prefs.getString(KEY_TOKEN_IV, null);
        String ctB64 = prefs.getString(KEY_TOKEN_CIPHERTEXT, null);
        if (ivB64 == null || ctB64 == null) return null;

        try {
            byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);
            byte[] ciphertext = Base64.decode(ctB64, Base64.NO_WRAP);

            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            // If decryption fails (e.g., key invalidated), treat as missing and clear.
            clearAuthToken();
            return null;
        }
    }

    public void clearAuthToken() {
        prefs.edit()
                .remove(KEY_TOKEN_IV)
                .remove(KEY_TOKEN_CIPHERTEXT)
                .apply();
    }

    private void ensureKeyExists() {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);
            if (ks.containsAlias(KEY_ALIAS)) return;

            KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    // If you want to require user authentication (biometric/device credential),
                    // you can enable it here. Keeping it lightweight and compatible by default.
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create keystore key", e);
        }
    }

    private SecretKey getSecretKey() throws GeneralSecurityException {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);
            KeyStore.Entry entry = ks.getEntry(KEY_ALIAS, null);
            if (!(entry instanceof KeyStore.SecretKeyEntry)) {
                throw new GeneralSecurityException("Not a SecretKeyEntry");
            }
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        } catch (GeneralSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException("Failed to load secret key", e);
        }
    }
}

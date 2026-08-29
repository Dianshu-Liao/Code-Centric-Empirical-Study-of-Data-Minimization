package com.example.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.example.util.Logger;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages cryptographic key lifecycle using AndroidKeyStore (hardware-backed keystore).
 * Uses AES-256-GCM for authenticated encryption at rest without hardcoded credentials.
 */
public class KeyStoreManager {

    private static final String TAG = "KeyStoreManager";
    private static final String KEY_STORE_PROVIDER = "AndroidKeyStore";
    private static final String ALIAS_PREF_KEY = "TaskManagerPrefKey_V1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;

    private static KeyStoreManager instance;

    private KeyStoreManager() {
        initKeyStore();
    }

    public static synchronized KeyStoreManager getInstance() {
        if (instance == null) {
            instance = new KeyStoreManager();
        }
        return instance;
    }

    private void initKeyStore() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEY_STORE_PROVIDER);
            keyStore.load(null);

            if (!keyStore.containsAlias(ALIAS_PREF_KEY)) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, KEY_STORE_PROVIDER);

                KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                        ALIAS_PREF_KEY,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build();

                keyGenerator.init(spec);
                keyGenerator.generateKey();
                Logger.d(TAG, "Hardware-backed AES-256 key generated in AndroidKeyStore.");
            }
        } catch (Exception e) {
            Logger.e(TAG, "Failed to initialize AndroidKeyStore", e);
        }
    }

    private SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEY_STORE_PROVIDER);
        keyStore.load(null);
        KeyStore.SecretKeyEntry secretKeyEntry = (KeyStore.SecretKeyEntry) keyStore.getEntry(ALIAS_PREF_KEY, null);
        return secretKeyEntry.getSecretKey();
    }

    /**
     * Encrypts plaintext string using AES-256-GCM.
     * Returns Base64 encoded string containing IV + Ciphertext.
     */
    public String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) return plainText;
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey());
            byte[] iv = cipher.getIV();
            byte[] cipherText = cipher.doFinal(plainText.getBytes("UTF-8"));

            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);

            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            Logger.e(TAG, "Error encrypting data", e);
            return plainText;
        }
    }

    /**
     * Decrypts Base64 string using AES-256-GCM.
     */
    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty()) return encryptedText;
        try {
            byte[] combined = Base64.decode(encryptedText, Base64.NO_WRAP);
            if (combined.length <= 12) return encryptedText; // Minimum GCM IV length is 12 bytes

            byte[] iv = new byte[12];
            byte[] cipherText = new byte[combined.length - 12];

            System.arraycopy(combined, 0, iv, 0, 12);
            System.arraycopy(combined, 12, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec);

            byte[] plainTextBytes = cipher.doFinal(cipherText);
            return new String(plainTextBytes, "UTF-8");
        } catch (Exception e) {
            Logger.e(TAG, "Error decrypting data", e);
            return encryptedText;
        }
    }

    /**
     * Invalidates and deletes the key upon account deletion / data wipe.
     */
    public void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEY_STORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(ALIAS_PREF_KEY)) {
                keyStore.deleteEntry(ALIAS_PREF_KEY);
                Logger.d(TAG, "Key deleted from AndroidKeyStore.");
            }
        } catch (Exception e) {
            Logger.e(TAG, "Error deleting key from AndroidKeyStore", e);
        }
    }
}

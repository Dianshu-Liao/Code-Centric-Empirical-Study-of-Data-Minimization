package com.example.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import com.example.BuildConfig;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Security & Encryption Helper.
 * Compliance & Data Minimization Features:
 * 1. Uses hardware-backed AndroidKeyStore to isolate cryptographic key material.
 * 2. Employs authenticated encryption AES-256-GCM (AES/GCM/NoPadding) with randomized IVs.
 * 3. Narrowly scopes key purpose (KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).
 * 4. Provides explicit key invalidation/deletion methods for logout/data reset events.
 */
public class EncryptionManager {

    private static final String TAG = "EncryptionManager";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "BookmarkTokenKeyAlias";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;

    public EncryptionManager() {
        initKeyStore();
    }

    private void initKeyStore() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);

            if (!keyStore.containsAlias(KEY_ALIAS)) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);

                KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true)
                        .build();

                keyGenerator.init(keyGenParameterSpec);
                keyGenerator.generateKey();

                if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Hardware-backed AES-256 key generated in AndroidKeyStore.");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize KeyStore or generate key", e);
            }
        }
    }

    /**
     * Encrypts plaintext string using AES-256-GCM authenticated encryption.
     * Combines IV + Ciphertext into a single Base64 encoded string.
     */
    public String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) {
            return null;
        }

        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);

            SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            // Prefix payload with IV length and IV
            byte[] combined = new byte[1 + iv.length + cipherText.length];
            combined[0] = (byte) iv.length;
            System.arraycopy(iv, 0, combined, 1, iv.length);
            System.arraycopy(cipherText, 0, combined, 1 + iv.length, cipherText.length);

            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    /**
     * Decrypts Base64 string using AES-256-GCM.
     */
    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty()) {
            return null;
        }

        try {
            byte[] combined = Base64.decode(encryptedText, Base64.NO_WRAP);
            int ivLength = combined[0];

            byte[] iv = new byte[ivLength];
            System.arraycopy(combined, 1, iv, 0, ivLength);

            int cipherTextLength = combined.length - 1 - ivLength;
            byte[] cipherText = new byte[cipherTextLength];
            System.arraycopy(combined, 1 + ivLength, cipherText, 0, cipherTextLength);

            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);

            SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);

            byte[] plainTextBytes = cipher.doFinal(cipherText);
            return new String(plainTextBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * Invalidates and deletes the key from KeyStore on credential reset or user logout.
     */
    public void invalidateKeys() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key " + KEY_ALIAS + " deleted from AndroidKeyStore.");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to delete KeyStore key", e);
            }
        }
    }
}

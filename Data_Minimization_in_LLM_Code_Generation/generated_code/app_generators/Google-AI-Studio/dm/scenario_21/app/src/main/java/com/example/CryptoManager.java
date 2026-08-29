package com.example;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages cryptographic operations using AndroidKeyStore with AES-256-GCM mode.
 * Ensures hardware-backed key isolation and prevents key material exposure.
 */
public class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_TAG_LENGTH = 128;
    private static final int IV_LENGTH_BYTES = 12;

    private final KeyStore keyStore;

    public CryptoManager() {
        try {
            keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
        } catch (Exception e) {
            AppLogger.e(TAG, "Failed to initialize AndroidKeyStore", e);
            throw new RuntimeException("KeyStore initialization error", e);
        }
    }

    /**
     * Gets or creates a narrowly scoped AES-256 secret key in AndroidKeyStore.
     */
    public SecretKey getOrCreateSecretKey(String keyAlias, boolean requireUserAuth) {
        try {
            if (keyStore.containsAlias(keyAlias)) {
                KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) keyStore.getEntry(keyAlias, null);
                if (entry != null) {
                    return entry.getSecretKey();
                }
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

            KeyGenParameterSpec.Builder specBuilder = new KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE);

            if (requireUserAuth) {
                specBuilder.setUserAuthenticationRequired(true);
            }

            keyGenerator.init(specBuilder.build());
            return keyGenerator.generateKey();
        } catch (Exception e) {
            AppLogger.e(TAG, "Error generating or retrieving key for alias: " + keyAlias, e);
            return null;
        }
    }

    /**
     * Encrypts plaintext string using AES-256-GCM.
     * Returns Base64-encoded string containing IV prepended to Ciphertext.
     */
    public String encrypt(String alias, String plainText) {
        if (plainText == null) return null;
        try {
            SecretKey secretKey = getOrCreateSecretKey(alias, false);
            if (secretKey == null) return null;

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);

            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            AppLogger.e(TAG, "Encryption failed for key alias", e);
            return null;
        }
    }

    /**
     * Decrypts Base64-encoded ciphertext using AES-256-GCM.
     */
    public String decrypt(String alias, String encryptedData) {
        if (encryptedData == null) return null;
        try {
            SecretKey secretKey = getOrCreateSecretKey(alias, false);
            if (secretKey == null) return null;

            byte[] combined = Base64.decode(encryptedData, Base64.NO_WRAP);
            if (combined.length <= IV_LENGTH_BYTES) return null;

            byte[] iv = new byte[IV_LENGTH_BYTES];
            byte[] cipherText = new byte[combined.length - IV_LENGTH_BYTES];

            System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTES);
            System.arraycopy(combined, IV_LENGTH_BYTES, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] plainTextBytes = cipher.doFinal(cipherText);
            return new String(plainTextBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            AppLogger.e(TAG, "Decryption failed for key alias", e);
            return null;
        }
    }

    /**
     * Obtains an initialized Cipher instance for BiometricPrompt CryptoObject binding.
     */
    public Cipher getCipherForBiometric(String alias, int mode, byte[] iv) {
        try {
            SecretKey secretKey = getOrCreateSecretKey(alias, true);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            if (mode == Cipher.ENCRYPT_MODE) {
                cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            } else {
                GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
                cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
            }
            return cipher;
        } catch (Exception e) {
            AppLogger.e(TAG, "Failed to create cipher for biometric operation", e);
            return null;
        }
    }

    /**
     * Invalidates and deletes key material when no longer needed (e.g. on logout).
     */
    public void deleteKey(String keyAlias) {
        try {
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias);
                AppLogger.i(TAG, "Successfully purged key material from KeyStore");
            }
        } catch (Exception e) {
            AppLogger.e(TAG, "Failed to delete key alias from KeyStore", e);
        }
    }
}

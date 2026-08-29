package com.weatherapp.util;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Encryption utility backed by AndroidKeyStore hardware.
 *
 * - Keys are generated in the hardware-backed keystore (TEE/StrongBox).
 * - AES-256-GCM is used for authenticated encryption (confidentiality + integrity).
 * - Each key is scoped to a single purpose (weather cache encryption).
 * - No key material is ever exposed to application memory beyond the KeyStore handle.
 * - Deprecated algorithms (DES, 3DES, AES-ECB, AES-CBC) are NOT used.
 */
public final class CryptoUtil {

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "weather_cache_encryption_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128; // bits
    private static final int GCM_IV_LENGTH = 12;   // bytes

    private CryptoUtil() {
        throw new AssertionError("No instances");
    }

    /**
     * Generates (or retrieves) a hardware-backed AES-256 key scoped
     * exclusively to GCM encryption/decryption.
     */
    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (entry != null) {
                return entry.getSecretKey();
            }
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build();

        keyGenerator.init(spec);
        return keyGenerator.generateKey();
    }

    /**
     * Encrypts plaintext using AES-256-GCM with a random IV.
     * Returns IV (12 bytes) + ciphertext + GCM tag concatenated.
     */
    public static byte[] encrypt(String plaintext) throws Exception {
        if (plaintext == null) return null;

        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] iv = cipher.getIV();
        byte[] ciphertext = cipher.doFinal(
                plaintext.getBytes(StandardCharsets.UTF_8));

        // Prepend IV to ciphertext for later decryption
        byte[] result = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);

        return result;
    }

    /**
     * Decrypts ciphertext produced by {@link #encrypt(String)}.
     */
    public static String decrypt(byte[] encrypted) throws Exception {
        if (encrypted == null || encrypted.length < GCM_IV_LENGTH + GCM_TAG_LENGTH / 8) {
            return null;
        }

        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        // Extract IV from the beginning
        GCMParameterSpec spec = new GCMParameterSpec(
                GCM_TAG_LENGTH, encrypted, 0, GCM_IV_LENGTH);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] plaintext = cipher.doFinal(
                encrypted, GCM_IV_LENGTH, encrypted.length - GCM_IV_LENGTH);

        return new String(plaintext, StandardCharsets.UTF_8);
    }

    /**
     * Removes the encryption key from the keystore.
     * Call on credential reset or app data clear.
     */
    public static void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                LogUtils.i("CryptoUtil", "Encryption key deleted from keystore");
            }
        } catch (Exception e) {
            LogUtils.e("CryptoUtil", "Failed to delete key", e);
        }
    }
}

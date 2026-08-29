package com.receiptscanner.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.receiptscanner.BuildConfig;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Security utilities using AndroidKeyStore for hardware-backed key storage.
 *
 * Design principles (data minimization compliance):
 * - Keys stored in AndroidKeyStore (hardware-backed, never in app memory/storage)
 * - AES-256-GCM (authenticated encryption) - no deprecated ECB/CBC modes
 * - Each key has a single narrowly scoped purpose
 * - Keys bound to device, invalidated on app uninstall
 * - No hardcoded keys or passwords anywhere
 */
public final class SecurityUtils {

    private static final String TAG = "SecurityUtils";

    /** AndroidKeyStore provider name. */
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";

    /** Key alias scoped exclusively to expense field encryption. */
    private static final String EXPENSE_ENCRYPTION_KEY_ALIAS = "receipt_scanner_expense_key";

    /** AES-GCM parameters. */
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    private SecurityUtils() {}

    /**
     * Initializes the encryption key in AndroidKeyStore if it doesn't exist.
     * Called once during app startup. The key is hardware-backed and never
     * leaves the secure hardware boundary.
     */
    public static void initKeyStore() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);

            if (!keyStore.containsAlias(EXPENSE_ENCRYPTION_KEY_ALIAS)) {
                if (BuildConfig.ENABLE_LOGGING) {
                    android.util.Log.d(TAG, "Generating new AES-256 key in AndroidKeyStore");
                }
                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
                KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                        EXPENSE_ENCRYPTION_KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build();
                keyGenerator.init(spec);
                keyGenerator.generateKey();
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Failed to initialize AndroidKeyStore key", e);
            }
            throw new SecurityException("KeyStore initialization failed", e);
        }
    }

    /**
     * Encrypts plaintext using AES-256-GCM with a hardware-backed key.
     *
     * @param plaintext The data to encrypt
     * @return Base64-encoded string containing IV + ciphertext
     */
    public static String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return "";
        }
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(
                    plaintext.getBytes(StandardCharsets.UTF_8));

            // Prepend IV to ciphertext: IV (12 bytes) + ciphertext
            byte[] combined = new byte[GCM_IV_LENGTH_BYTES + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(ciphertext, 0, combined, GCM_IV_LENGTH_BYTES, ciphertext.length);

            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Encryption failed", e);
            }
            throw new SecurityException("Encryption failed", e);
        }
    }

    /**
     * Decrypts ciphertext previously encrypted with {@link #encrypt(String)}.
     *
     * @param encryptedBase64 Base64-encoded IV + ciphertext
     * @return Decrypted plaintext, or empty string if input is empty
     */
    public static String decrypt(String encryptedBase64) {
        if (encryptedBase64 == null || encryptedBase64.isEmpty()) {
            return "";
        }
        try {
            byte[] combined = Base64.decode(encryptedBase64, Base64.NO_WRAP);

            if (combined.length < GCM_IV_LENGTH_BYTES + 1) {
                return "";
            }

            // Extract IV and ciphertext
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(combined, GCM_IV_LENGTH_BYTES, ciphertext,
                    0, ciphertext.length);

            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Decryption failed", e);
            }
            return "";
        }
    }

    /**
     * Removes the encryption key from AndroidKeyStore.
     * Call on app data reset or when keys are no longer needed.
     */
    public static void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            if (keyStore.containsAlias(EXPENSE_ENCRYPTION_KEY_ALIAS)) {
                keyStore.deleteEntry(EXPENSE_ENCRYPTION_KEY_ALIAS);
                if (BuildConfig.ENABLE_LOGGING) {
                    android.util.Log.d(TAG, "Encryption key deleted from KeyStore");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Failed to delete key", e);
            }
        }
    }

    private static SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);
        return ((KeyStore.SecretKeyEntry) keyStore.getEntry(
                EXPENSE_ENCRYPTION_KEY_ALIAS, null)).getSecretKey();
    }
}

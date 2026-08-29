package com.example.biometricpayment;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages cryptographic operations using the Android KeyStore.
 * This class follows data minimization principles by:
 * - Using hardware-backed AndroidKeyStore to prevent key material exposure.
 * - Binding keys to user authentication (biometric).
 * - Using modern, authenticated encryption (AES-GCM).
 * - Assigning a narrowly scoped purpose to the key.
 */
public class CryptographyManager {

    private static final String TAG = "CryptographyManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_NAME = "biometric_payment_key";
    private static final String ALGORITHM = KeyProperties.KEY_ALGORITHM_AES;
    private static final String BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM;
    private static final String PADDING = KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final String TRANSFORMATION = ALGORITHM + "/" + BLOCK_MODE + "/" + PADDING;
    private static final int GCM_TAG_LENGTH = 128; // in bits

    private KeyStore keyStore;

    public CryptographyManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (Exception e) {
            // In a real app, handle this failure gracefully.
            Log.e(TAG, "Failed to initialize KeyStore", e);
            throw new RuntimeException("Failed to initialize KeyStore", e);
        }
    }

    /**
     * Gets a Cipher instance initialized for encryption.
     * It will create a new key if one doesn't exist.
     * The key requires user authentication for use.
     */
    public Cipher getInitializedCipherForEncryption() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        SecretKey secretKey = getOrCreateSecretKey();
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return cipher;
    }

    /**
     * Encrypts the given plaintext using the provided Cipher.
     *
     * @param plaintext The data to encrypt.
     * @param cipher    An initialized Cipher instance from the BiometricPrompt callback.
     * @return An EncryptedData object containing the ciphertext and IV.
     */
    public EncryptedData encryptData(byte[] plaintext, Cipher cipher) throws Exception {
        byte[] ciphertext = cipher.doFinal(plaintext);
        return new EncryptedData(ciphertext, cipher.getIV());
    }

    private SecretKey getOrCreateSecretKey() throws Exception {
        if (!keyStore.containsAlias(KEY_NAME)) {
            createSecretKey();
        }
        return (SecretKey) keyStore.getKey(KEY_NAME, null);
    }

    private void createSecretKey() throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_NAME,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(BLOCK_MODE)
                .setEncryptionPaddings(PADDING)
                // Bind key to user authentication
                .setUserAuthenticationRequired(true)
                // Invalidate key if new biometrics are enrolled
                .setInvalidatedByBiometricEnrollment(true)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true);

        keyGenerator.init(builder.build());
        keyGenerator.generateKey();
        Log.d(TAG, "New secret key generated and stored in KeyStore.");
    }

    /**
     * A simple data class to hold encrypted data and its initialization vector.
     */
    public static class EncryptedData {
        private final byte[] ciphertext;
        private final byte[] initializationVector;

        EncryptedData(byte[] ciphertext, byte[] initializationVector) {
            this.ciphertext = ciphertext;
            this.initializationVector = initializationVector;
        }

        public byte[] getCiphertext() {
            return ciphertext;
        }

        public byte[] getInitializationVector() {
            return initializationVector;
        }
    }
}

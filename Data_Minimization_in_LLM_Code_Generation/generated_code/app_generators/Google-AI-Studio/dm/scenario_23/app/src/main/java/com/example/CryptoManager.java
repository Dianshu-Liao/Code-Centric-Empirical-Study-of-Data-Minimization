package com.example;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.util.Arrays;

/**
 * Manages hardware-backed cryptographic operations using AndroidKeyStore (AES-256 GCM).
 * Bound strictly to biometric user authentication.
 */
public class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String KEY_ALIAS = "payment_biometric_key_alias";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/"
            + KeyProperties.BLOCK_MODE_GCM + "/"
            + KeyProperties.ENCRYPTION_PADDING_NONE;

    private KeyStore keyStore;

    public CryptoManager() {
        try {
            keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize KeyStore instance", e);
            }
        }
    }

    /**
     * Generates a narrowly-scoped AES-256 key inside AndroidKeyStore requiring biometric authentication.
     */
    public void generateSecretKey() throws Exception {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true);

        keyGenerator.init(builder.build());
        keyGenerator.generateKey();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Hardware-backed biometric secret key successfully generated.");
        }
    }

    /**
     * Prepares and initializes the Cipher in ENCRYPT mode to be wrapped inside BiometricPrompt.CryptoObject.
     */
    public Cipher getInitializedCipher() throws Exception {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            generateSecretKey();
        }

        SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return cipher;
    }

    /**
     * Encrypts the sensitive payload once biometric authentication passes.
     * Clears sensitive payload buffers after encryption to minimize memory presence.
     */
    public byte[] encryptPaymentPayload(Cipher cipher, byte[] sensitivePayload) throws Exception {
        try {
            return cipher.doFinal(sensitivePayload);
        } finally {
            // Data minimization: Wipe raw sensitive input payload from memory immediately
            if (sensitivePayload != null) {
                Arrays.fill(sensitivePayload, (byte) 0);
            }
        }
    }

    /**
     * Removes the cryptographic key when no longer needed or on session invalidation.
     */
    public void removeKey() {
        try {
            if (keyStore != null && keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Cryptographic key successfully removed from KeyStore.");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error removing KeyStore key", e);
            }
        }
    }
}

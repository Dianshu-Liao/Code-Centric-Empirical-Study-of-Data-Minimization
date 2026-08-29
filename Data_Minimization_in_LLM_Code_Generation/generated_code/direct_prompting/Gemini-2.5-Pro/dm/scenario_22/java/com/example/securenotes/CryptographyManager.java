package com.example.securenotes;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Handles cryptographic operations for the application.
 * Follows data minimization and security best practices.
 */
public class CryptographyManager {

    private static final String TAG = "CryptographyManager";
    private static final int GCM_TAG_LENGTH = 128;
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "SecureNotesKey";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/" +
            KeyProperties.BLOCK_MODE_GCM + "/" +
            KeyProperties.ENCRYPTION_PADDING_NONE;

    private KeyStore keyStore;

    public CryptographyManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            // Guard log statements to suppress sensitive output in production builds.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize KeyStore", e);
            }
        }
    }

    /**
     * Gets a Cipher for encryption.
     */
    public Cipher getCipherForEncryption() throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidKeyException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey());
        return cipher;
    }

    /**
     * Gets a Cipher for decryption.
     */
    public Cipher getCipherForDecryption(byte[] initializationVector) throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidAlgorithmParameterException, InvalidKeyException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, initializationVector);
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec);
        return cipher;
    }

    /**
     * Encrypts data using the provided cipher.
     */
    public EncryptedData encryptData(String plaintext, Cipher cipher) throws BadPaddingException, IllegalBlockSizeException {
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes());
        return new EncryptedData(ciphertext, cipher.getIV());
    }

    /**
     * Decrypts data using the provided cipher.
     */
    public String decryptData(byte[] ciphertext, Cipher cipher) throws BadPaddingException, IllegalBlockSizeException {
        byte[] plaintext = cipher.doFinal(ciphertext);
        return new String(plaintext);
    }

    private SecretKey getOrCreateSecretKey() {
        try {
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                createSecretKey();
            }
            return getSecretKey();
        } catch (KeyStoreException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error checking or creating key", e);
            }
            return null;
        }
    }

    private void createSecretKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            // Data Minimization Guideline: Use hardware-backed keystores (AndroidKeyStore).
            // Data Minimization Guideline: Bind sensitive keys to user authentication.
            // Data Minimization Guideline: Assign each key a narrowly scoped purpose.
            KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUserAuthenticationRequired(true) // Key can only be used after user authenticates.
                    .setKeySize(256);

            // On Android R (API 30) and above, we can set an auth timeout.
            // For simplicity and max security, we don't set it, meaning auth is required for every use.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                 builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
            }

            keyGenerator.init(builder.build());
            keyGenerator.generateKey();
        } catch (NoSuchAlgorithmException | NoSuchProviderException | InvalidAlgorithmParameterException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to create secret key", e);
            }
        }
    }

    private SecretKey getSecretKey() {
        try {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to get secret key", e);
            }
            return null;
        }
    }

    /**
     * Data class to hold both ciphertext and the initialization vector (IV).
     */
    public static class EncryptedData {
        public final byte[] ciphertext;
        public final byte[] initializationVector;

        public EncryptedData(byte[] ciphertext, byte[] initializationVector) {
            this.ciphertext = ciphertext;
            this.initializationVector = initializationVector;
        }
    }
}

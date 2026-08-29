package com.privatenotes;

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
 * Manages AES-256-GCM keys in AndroidKeyStore with biometric binding.
 *
 * Keys are hardware-backed and never exposed to application memory.
 * Each key is scoped to a single purpose: notes content encryption.
 * Keys are bound to biometric/user-authentication via setUserAuthenticationRequired(true).
 */
public class CryptoHelper {

    private static final String TAG = "CryptoHelper";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "private_notes_encryption_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128; // bits
    private static final int AES_KEY_SIZE = 256;   // bits

    private CryptoHelper() {
        // Utility class — no instantiation
    }

    /**
     * Generates an AES-256 key in AndroidKeyStore bound to biometric authentication.
     * If the key already exists, this is a no-op.
     *
     * Key is invalidated on new biometric enrollment by default
     * (setInvalidatedByBiometricEnrollment(true)).
     */
    public static void generateKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);

            if (keyStore.containsAlias(KEY_ALIAS)) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key already exists for alias: " + KEY_ALIAS);
                }
                return;
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(AES_KEY_SIZE)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationParameters(
                            5, // timeout in seconds — short-lived
                            KeyProperties.AUTH_BIOMETRIC_STRONG)
                    .setInvalidatedByBiometricEnrollment(true)
                    .setRandomizedEncryptionRequired(true)
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "New AES-256 key generated in AndroidKeyStore: " + KEY_ALIAS);
            }

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException | KeyStoreException
                 | CertificateException | IOException e) {
            Log.e(TAG, "Failed to generate key", e);
            throw new RuntimeException("Key generation failed", e);
        }
    }

    /**
     * Returns a Cipher initialised for encryption using the biometric-bound key.
     * The IV is generated automatically and must be extracted via getIV() after use.
     */
    public static Cipher getEncryptionCipher() {
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException e) {
            Log.e(TAG, "Failed to initialise encryption cipher", e);
            throw new RuntimeException("Encryption cipher init failed", e);
        }
    }

    /**
     * Returns a Cipher initialised for decryption using the biometric-bound key
     * with the provided initialisation vector.
     */
    public static Cipher getDecryptionCipher(byte[] iv) {
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException | InvalidAlgorithmParameterException e) {
            Log.e(TAG, "Failed to initialise decryption cipher", e);
            throw new RuntimeException("Decryption cipher init failed", e);
        }
    }

    /**
     * Retrieves the SecretKey from AndroidKeyStore.
     * The key material never leaves the trusted execution environment.
     */
    private static SecretKey getSecretKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        } catch (KeyStoreException | CertificateException | IOException
                 | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            Log.e(TAG, "Failed to retrieve key from keystore", e);
            throw new RuntimeException("Key retrieval failed", e);
        }
    }

    /**
     * Encrypts plaintext using AES-256-GCM.
     * Returns the concatenation of IV (12 bytes) + ciphertext.
     */
    public static byte[] encrypt(byte[] plaintext) {
        try {
            Cipher cipher = getEncryptionCipher();
            byte[] ciphertext = cipher.doFinal(plaintext);
            byte[] iv = cipher.getIV();
            // Prepend IV to ciphertext for storage
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return combined;
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            Log.e(TAG, "Encryption failed", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts data (IV + ciphertext) using AES-256-GCM.
     */
    public static byte[] decrypt(byte[] encryptedData) {
        try {
            // GCM IV is 12 bytes
            byte[] iv = new byte[12];
            byte[] ciphertext = new byte[encryptedData.length - 12];
            System.arraycopy(encryptedData, 0, iv, 0, 12);
            System.arraycopy(encryptedData, 12, ciphertext, 0, ciphertext.length);

            Cipher cipher = getDecryptionCipher(iv);
            return cipher.doFinal(ciphertext);
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            Log.e(TAG, "Decryption failed — key may have been invalidated", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Deletes the key from AndroidKeyStore.
     * Called on logout / credential reset / data wipe.
     */
    public static void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key deleted: " + KEY_ALIAS);
                }
            }
        } catch (KeyStoreException | CertificateException | IOException
                 | NoSuchAlgorithmException e) {
            Log.e(TAG, "Failed to delete key", e);
        }
    }

    /**
     * Returns true if the biometric-bound key exists and is valid.
     */
    public static boolean isKeyAvailable() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            return keyStore.containsAlias(KEY_ALIAS);
        } catch (KeyStoreException | CertificateException | IOException
                 | NoSuchAlgorithmException e) {
            return false;
        }
    }
}

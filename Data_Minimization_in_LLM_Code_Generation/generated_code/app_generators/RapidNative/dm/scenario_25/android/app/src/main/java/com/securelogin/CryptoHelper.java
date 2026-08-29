package com.securelogin;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.SecureRandom;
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
 * Cryptographic helper using AndroidKeyStore for hardware-backed key storage.
 *
 * - Keys stored in AndroidKeyStore (hardware-backed, never exposed to app memory).
 * - AES-256-GCM: authenticated encryption providing both confidentiality and integrity.
 * - Each key has a narrowly scoped purpose (credential encryption only).
 * - Keys can be bound to biometric authentication via setUserAuthenticationRequired().
 * - No hardcoded keys, no deprecated algorithms, no ECB/CBC modes.
 */
public class CryptoHelper {

    private static final String TAG = "CryptoHelper";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    // Key alias — single-purpose, credential encryption only
    private static final String CREDENTIAL_KEY_ALIAS = "secure_login_credential_key";

    // AES-GCM parameters
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int AES_KEY_SIZE_BITS = 256;

    // Prevent instantiation
    private CryptoHelper() {}

    /**
     * Generates an AES-256 key in AndroidKeyStore if one does not already exist.
     * The key never leaves the secure hardware-backed keystore.
     *
     * @param requireUserAuthentication If true, key use requires biometric/device credential.
     */
    public static void generateKey(boolean requireUserAuthentication) {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);

            if (keyStore.containsAlias(CREDENTIAL_KEY_ALIAS)) {
                if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Credential key already exists, skipping generation");
                }
                return;
            }

            KeyGenParameterSpec.Builder specBuilder = new KeyGenParameterSpec.Builder(
                    CREDENTIAL_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(AES_KEY_SIZE_BITS)
                    .setRandomizedEncryptionRequired(true);

            // When biometric is enabled, bind key to user authentication
            if (requireUserAuthentication) {
                specBuilder.setUserAuthenticationRequired(true);
                // Invalidate key on biometric enrollment changes (security best-practice)
                specBuilder.setInvalidatedByBiometricEnrollment(true);
                // Require strong biometric (Class 3) when available
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    specBuilder.setUnlockedDeviceRequired(true);
                }
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            keyGenerator.init(specBuilder.build());
            keyGenerator.generateKey();

            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Credential key generated successfully in AndroidKeyStore");
            }

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException | KeyStoreException
                | CertificateException | IOException e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Failed to generate credential key", e);
            }
        }
    }

    /**
     * Encrypts the given plaintext using AES-256-GCM.
     * Returns IV + ciphertext concatenated (IV is prepended for storage).
     *
     * @param plaintext Data to encrypt.
     * @return IV (12 bytes) || ciphertext, or null on failure.
     */
    public static byte[] encrypt(byte[] plaintext) {
        try {
            SecretKey key = getSecretKey();
            if (key == null) return null;

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext);

            // Prepend IV to ciphertext for storage
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            outputStream.write(iv);
            outputStream.write(ciphertext);
            return outputStream.toByteArray();

        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | IllegalBlockSizeException
                | BadPaddingException | IOException e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    /**
     * Decrypts data previously encrypted with encrypt().
     *
     * @param encryptedData IV (12 bytes) || ciphertext.
     * @return Decrypted plaintext, or null on failure.
     */
    public static byte[] decrypt(byte[] encryptedData) {
        try {
            SecretKey key = getSecretKey();
            if (key == null) return null;

            if (encryptedData.length < GCM_IV_LENGTH_BYTES) {
                if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                    Log.e(TAG, "Encrypted data too short to contain IV");
                }
                return null;
            }

            // Split IV from ciphertext
            ByteBuffer byteBuffer = ByteBuffer.wrap(encryptedData);
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            byteBuffer.get(iv);
            byte[] ciphertext = new byte[byteBuffer.remaining()];
            byteBuffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(ciphertext);

        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | InvalidAlgorithmParameterException
                | IllegalBlockSizeException | BadPaddingException e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * Retrieves the secret key from AndroidKeyStore.
     */
    private static SecretKey getSecretKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            return (SecretKey) keyStore.getKey(CREDENTIAL_KEY_ALIAS, null);
        } catch (KeyStoreException | CertificateException | IOException
                | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Failed to retrieve key from AndroidKeyStore", e);
            }
            return null;
        }
    }

    /**
     * Removes the credential encryption key from AndroidKeyStore.
     * Called on logout or credential reset.
     */
    public static void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(CREDENTIAL_KEY_ALIAS)) {
                keyStore.deleteEntry(CREDENTIAL_KEY_ALIAS);
                if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Credential key deleted from AndroidKeyStore");
                }
            }
        } catch (KeyStoreException | CertificateException | IOException
                | NoSuchAlgorithmException e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Failed to delete credential key", e);
            }
        }
    }

    /**
     * Returns whether the credential key exists in the keystore.
     */
    public static boolean hasKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            return keyStore.containsAlias(CREDENTIAL_KEY_ALIAS);
        } catch (KeyStoreException | CertificateException | IOException
                | NoSuchAlgorithmException e) {
            return false;
        }
    }
}

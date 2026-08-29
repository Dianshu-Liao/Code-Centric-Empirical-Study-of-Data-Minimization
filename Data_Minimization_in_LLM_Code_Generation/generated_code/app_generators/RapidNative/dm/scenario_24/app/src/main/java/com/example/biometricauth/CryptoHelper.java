package com.example.biometricauth;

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
 * CryptoHelper manages AES-256-GCM keys stored in AndroidKeyStore.
 * Keys are hardware-backed and bound to biometric authentication.
 * Each key has a narrowly scoped purpose and a defined validity duration.
 */
public class CryptoHelper {

    private static final String TAG = "CryptoHelper";

    // AndroidKeyStore provider for hardware-backed key storage
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    // Key alias — scoped exclusively to biometric auth
    private static final String KEY_ALIAS = "biometric_auth_key";

    // Authenticated encryption: AES-256 in GCM mode (no padding required)
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    // Key validity duration in seconds (12 hours)
    private static final int USER_AUTH_DURATION_SECONDS = 43200;

    // GCM tag length in bits
    private static final int GCM_TAG_LENGTH = 128;

    /**
     * Generates an AES-256 key and returns an encrypt-mode Cipher for CryptoObject binding.
     * Each call generates a fresh key (previous key is replaced).
     *
     * @return Initialized Cipher for encryption, or null on failure.
     */
    public Cipher getEncryptCipher() {
        try {
            generateKey();

            final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            final SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);

            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return cipher;
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException
                | IOException | UnrecoverableKeyException | NoSuchPaddingException
                | InvalidKeyException e) {
            if (BuildConfig.DEBUG_LOG) {
                Log.e(TAG, "Failed to initialize encrypt cipher", e);
            }
            return null;
        }
    }

    /**
     * Initializes the Cipher in decrypt mode using the IV from the encrypt cipher.
     *
     * @param iv Initialization Vector extracted from the encrypt operation.
     * @return Initialized Cipher for decryption, or null on failure.
     */
    public Cipher getDecryptCipher(byte[] iv) {
        try {
            final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            final SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);

            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            final GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
            return cipher;
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException
                | IOException | UnrecoverableKeyException | NoSuchPaddingException
                | InvalidKeyException | InvalidAlgorithmParameterException e) {
            if (BuildConfig.DEBUG_LOG) {
                Log.e(TAG, "Failed to initialize decrypt cipher", e);
            }
            return null;
        }
    }

    /**
     * Generates a fresh AES-256 key in AndroidKeyStore.
     * The key is hardware-backed and requires biometric authentication for each use.
     * Previous key (if any) is deleted first to ensure atomic replacement.
     */
    private void generateKey() {
        try {
            final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);

            // Remove existing key to ensure clean generation
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }

            final KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            final KeyGenParameterSpec keySpec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    // Require biometric authentication for every key use
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationValidityDurationSeconds(USER_AUTH_DURATION_SECONDS)
                    // Invalidate key when biometrics change (new enrollment/removal)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build();

            keyGenerator.init(keySpec);
            keyGenerator.generateKey();

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException | KeyStoreException
                | CertificateException | IOException e) {
            if (BuildConfig.DEBUG_LOG) {
                Log.e(TAG, "Failed to generate key", e);
            }
        }
    }

    /**
     * Removes the biometric-bound key from the keystore.
     * Call this on logout, account deletion, or credential reset.
     */
    public void deleteKey() {
        try {
            final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (KeyStoreException | CertificateException
                | NoSuchAlgorithmException | IOException e) {
            if (BuildConfig.DEBUG_LOG) {
                Log.e(TAG, "Failed to delete key", e);
            }
        }
    }

    /**
     * Checks whether the biometric-bound key exists in the keystore.
     *
     * @return true if a key is enrolled and available.
     */
    public boolean isKeyAvailable() {
        try {
            final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            return keyStore.containsAlias(KEY_ALIAS);
        } catch (KeyStoreException | CertificateException
                | NoSuchAlgorithmException | IOException e) {
            return false;
        }
    }
}

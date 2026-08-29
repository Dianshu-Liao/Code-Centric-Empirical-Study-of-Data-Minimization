package com.paymentapp.biometric;

import com.paymentapp.BuildConfig;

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
 * Manages cryptographic operations using AndroidKeyStore.
 *
 * - Keys are stored in hardware-backed AndroidKeyStore, never in
 *   application-accessible storage.
 * - Uses AES-256-GCM (authenticated encryption) — no deprecated algorithms.
 * - Each key is scoped to a single purpose: payment confirmation signing.
 * - Keys are bound to biometric authentication via setUserAuthenticationRequired(true).
 * - Invalidated on credential change via setInvalidatedByBiometricEnrollment(true).
 * - Key material never exposed to application memory beyond SecretKey reference.
 */
public final class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "payment_biometric_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int AES_KEY_SIZE_BITS = 256;

    private static volatile CryptoManager instance;

    private CryptoManager() {}

    public static CryptoManager getInstance() {
        if (instance == null) {
            synchronized (CryptoManager.class) {
                if (instance == null) {
                    instance = new CryptoManager();
                }
            }
        }
        return instance;
    }

    /**
     * Creates or retrieves the AES-256 key from AndroidKeyStore.
     * The key requires user authentication (biometric or credential)
     * and is invalidated when new biometric enrollments are added.
     */
    public SecretKey getOrCreateKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);

            if (keyStore.containsAlias(KEY_ALIAS)) {
                return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            }

            return generateKey();
        } catch (KeyStoreException | CertificateException | IOException
                | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to retrieve key from KeyStore", e);
            }
            return null;
        }
    }

    private SecretKey generateKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(AES_KEY_SIZE_BITS)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationValidityDurationSeconds(-1)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build();

            keyGenerator.init(spec);
            return keyGenerator.generateKey();
        } catch (NoSuchAlgorithmException | InvalidAlgorithmParameterException
                | NoSuchProviderException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to generate key", e);
            }
            return null;
        }
    }

    /**
     * Returns a Cipher initialized for encryption, bound to the biometric-protected key.
     * The returned Cipher must be passed to BiometricPrompt via CryptoObject.
     */
    public Cipher getCipherForEncryption() {
        try {
            SecretKey key = getOrCreateKey();
            if (key == null) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize cipher for encryption", e);
            }
            return null;
        }
    }

    /**
     * Encrypts the given plaintext using AES-256-GCM.
     * The IV is prepended to the ciphertext for storage.
     *
     * @param plaintext data to encrypt
     * @param cipher    a Cipher already initialized for encryption
     * @return IV + ciphertext, or null on failure
     */
    public byte[] encrypt(byte[] plaintext, Cipher cipher) {
        if (plaintext == null || cipher == null) {
            return null;
        }
        try {
            byte[] ciphertext = cipher.doFinal(plaintext);
            byte[] iv = cipher.getIV();
            if (iv == null || iv.length != GCM_IV_LENGTH_BYTES) {
                return null;
            }
            byte[] combined = new byte[GCM_IV_LENGTH_BYTES + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(ciphertext, 0, combined, GCM_IV_LENGTH_BYTES, ciphertext.length);
            return combined;
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    /**
     * Decrypts data previously encrypted with encrypt().
     *
     * @param combined IV + ciphertext
     * @param cipher   a Cipher initialized for decryption
     * @return plaintext, or null on failure
     */
    public byte[] decrypt(byte[] combined, Cipher cipher) {
        if (combined == null || cipher == null || combined.length <= GCM_IV_LENGTH_BYTES) {
            return null;
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH_BYTES);

            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, GCM_IV_LENGTH_BYTES, ciphertext, 0, ciphertext.length);

            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec);
            return cipher.doFinal(ciphertext);
        } catch (InvalidKeyException | InvalidAlgorithmParameterException
                | BadPaddingException | IllegalBlockSizeException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * Removes the key from AndroidKeyStore. Call on credential reset or
     * when the key is no longer needed.
     */
    public void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (KeyStoreException | CertificateException | IOException
                | NoSuchAlgorithmException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to delete key", e);
            }
        }
    }
}

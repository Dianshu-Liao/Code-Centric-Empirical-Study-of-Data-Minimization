package com.securenotes.app;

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
import java.security.spec.AlgorithmParameterSpec;
import java.util.Date;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Handles all cryptographic operations using AndroidKeyStore.
 *
 * - AES-256-GCM (authenticated encryption — confidentiality + integrity).
 * - Keys are hardware-backed, never exposed to application memory beyond the TEE.
 * - Each key is scoped to a single purpose (note encryption).
 * - 12-byte IV/nonce generated per encryption operation.
 * - Keys invalidated on new biometric enrolment via setUserAuthenticationRequired(true).
 */
public final class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "secure_notes_master_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    /**
     * NIST SP 800-38D recommends a 96-bit (12-byte) IV for GCM.
     */
    private static final int GCM_IV_LENGTH_BYTES = 12;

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

    // ---------------------------------------------------------------------------------------------
    // Key lifecycle
    // ---------------------------------------------------------------------------------------------

    /**
     * Generates a new AES-256 key in AndroidKeyStore if one does not already exist.
     * The key is bound to user authentication (biometric or device credential).
     * Re-enrolment of biometrics invalidates the key by default.
     */
    public void generateKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key already exists for alias: " + KEY_ALIAS);
                }
                return;
            }
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            Log.e(TAG, "KeyStore check failed", e);
            return;
        }

        try {
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    // Hardware-backed
                    .setIsStrongBoxBacked(true)
                    // Require user authentication within the last 60 seconds
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationValidityDurationSeconds(60)
                    // Invalidate key on new biometric enrolment
                    .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                    // Key only usable within this device's secure hardware
                    .setKeyValidityStart(new Date())
                    // No end-date: invalidation is event-driven (logout / biometric change)
                    .build();

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            keyGenerator.init(spec);
            keyGenerator.generateKey();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "New AES-256 key generated in AndroidKeyStore");
            }
        } catch (NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException e) {
            Log.e(TAG, "Key generation failed", e);
            throw new RuntimeException("Failed to generate encryption key", e);
        }
    }

    /**
     * Removes the key from the KeyStore — used on logout, credential reset, or account deletion.
     */
    public void invalidateKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key deleted: " + KEY_ALIAS);
                }
            }
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            Log.e(TAG, "Key invalidation failed", e);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Encryption / Decryption
    // ---------------------------------------------------------------------------------------------

    /**
     * Encrypts {@code plaintext} using AES-256-GCM.
     *
     * @param plaintext the data to encrypt.
     * @return an {@link EncryptionResult} containing the ciphertext and the 12-byte IV.
     */
    public EncryptionResult encrypt(byte[] plaintext) {
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV(); // Auto-generated by the cipher
            byte[] ciphertext = cipher.doFinal(plaintext);

            return new EncryptionResult(ciphertext, iv);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | IllegalBlockSizeException
                | BadPaddingException e) {
            Log.e(TAG, "Encryption failed", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts {@code ciphertext} using the provided 12-byte IV and AES-256-GCM.
     *
     * @param ciphertext the encrypted data.
     * @param iv         the 12-byte initialisation vector used during encryption.
     * @return the decrypted plaintext.
     */
    public byte[] decrypt(byte[] ciphertext, byte[] iv) {
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            AlgorithmParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(ciphertext);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | InvalidAlgorithmParameterException
                | IllegalBlockSizeException | BadPaddingException e) {
            Log.e(TAG, "Decryption failed", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    public Cipher getDecryptionCipher(byte[] iv) {
        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            AlgorithmParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | InvalidAlgorithmParameterException e) {
            Log.e(TAG, "Failed to initialise decryption cipher", e);
            throw new RuntimeException("Cipher init failed", e);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Internal helpers
    // ---------------------------------------------------------------------------------------------

    private SecretKey getSecretKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException
                | IOException | UnrecoverableKeyException e) {
            Log.e(TAG, "Failed to retrieve key from KeyStore", e);
            throw new RuntimeException("Key retrieval failed", e);
        }
    }

    /**
     * Value object holding ciphertext + IV after an encryption operation.
     */
    public static final class EncryptionResult {
        public final byte[] ciphertext;
        public final byte[] iv;

        EncryptionResult(byte[] ciphertext, byte[] iv) {
            this.ciphertext = ciphertext;
            this.iv = iv;
        }
    }
}

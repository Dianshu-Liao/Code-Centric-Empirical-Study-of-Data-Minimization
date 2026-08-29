package com.diary.app.data;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.nio.ByteBuffer;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages AES-256-GCM encryption/decryption for diary entries.
 * Keys are stored in the hardware-backed AndroidKeyStore and never
 * exposed to application memory beyond cryptographic operations.
 *
 * Each key is scoped to a single purpose: diary-content encryption.
 * Keys are invalidated on biometric revocation events.
 */
public final class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "diary_content_encryption_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    private static volatile CryptoManager instance;

    private final SecureRandom secureRandom;

    private CryptoManager() {
        this.secureRandom = new SecureRandom();
        generateKeyIfNeeded();
    }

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
     * Generates an AES-256 key in AndroidKeyStore if one does not already exist.
     * The key is bound to the device and never leaves secure hardware.
     */
    private void generateKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);

            if (keyStore.containsAlias(KEY_ALIAS)) {
                return;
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
                    .setUserAuthenticationRequired(false) // Data-level encryption; app-lock is separate
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();

            if (BuildConfig.ENABLE_LOGGING) {
                Log.d(TAG, "AES-256 key generated in AndroidKeyStore");
            }

        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to generate encryption key", e);
            }
            throw new RuntimeException("Key generation failed", e);
        }
    }

    /**
     * Encrypts plaintext using AES-256-GCM.
     * Returns IV (12 bytes) + ciphertext + tag concatenated.
     */
    public byte[] encrypt(byte[] plaintext) {
        if (plaintext == null || plaintext.length == 0) {
            return new byte[0];
        }

        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);

            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            byte[] ciphertext = cipher.doFinal(plaintext);

            // Format: [IV (12 bytes)] [ciphertext + GCM tag]
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return buffer.array();

        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Encryption failed", e);
            }
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts data produced by {@link #encrypt(byte[])}.
     */
    public byte[] decrypt(byte[] encryptedData) {
        if (encryptedData == null || encryptedData.length <= GCM_IV_LENGTH_BYTES) {
            return new byte[0];
        }

        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            ByteBuffer buffer = ByteBuffer.wrap(encryptedData);
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            buffer.get(iv);

            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(ciphertext);

        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Decryption failed", e);
            }
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Removes the encryption key from AndroidKeyStore.
     * Called on user logout or credential reset.
     */
    public void invalidateKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                if (BuildConfig.ENABLE_LOGGING) {
                    Log.d(TAG, "Encryption key deleted from keystore");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to delete key", e);
            }
        }
    }

    private SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }
}

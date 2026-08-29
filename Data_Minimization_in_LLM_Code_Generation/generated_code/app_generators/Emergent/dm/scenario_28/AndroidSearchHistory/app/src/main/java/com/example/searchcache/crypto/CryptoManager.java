package com.example.searchcache.crypto;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.spec.AlgorithmParameterSpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Handles encryption of sensitive search terms before they are written to the
 * local database, and decryption when they are read back for display.
 *
 * Data-minimization / key-management guidelines applied here:
 *   - Keys live ONLY in the hardware-backed AndroidKeyStore. Raw key material is
 *     never exported into application memory or persisted to app storage, and
 *     nothing is hardcoded.
 *   - Authenticated encryption (AES-256/GCM/NoPadding) provides both
 *     confidentiality and integrity. Deprecated algorithms/modes (DES, 3DES,
 *     ECB, CBC-without-MAC) are never used.
 *   - A fresh random IV is generated for every encryption and stored alongside
 *     the ciphertext, so nonces are never reused.
 *   - The key has a single, narrowly scoped purpose (encrypt/decrypt search
 *     history) and can be invalidated via {@link #deleteKey()} on clear/reset.
 */
public final class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "search_history_aes_key_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int KEY_SIZE_BITS = 256;

    private final KeyStore keyStore;

    public CryptoManager() throws CryptoException {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (Exception e) {
            throw new CryptoException("Unable to initialize KeyStore", e);
        }
    }

    /**
     * Encrypts the given plaintext search term. A new IV is generated per call.
     */
    public EncryptedField encrypt(String plaintext) throws CryptoException {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return new EncryptedField(iv, ciphertext);
        } catch (Exception e) {
            throw new CryptoException("Encryption failed", e);
        }
    }

    /**
     * Decrypts a previously stored value using its IV. Integrity is verified by
     * the GCM auth tag; tampering results in an exception rather than garbage.
     */
    public String decrypt(byte[] iv, byte[] ciphertext) throws CryptoException {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            AlgorithmParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, getKey(), spec);
            byte[] plain = cipher.doFinal(ciphertext);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new CryptoException("Decryption failed", e);
        }
    }

    /**
     * Invalidates the encryption key. Called on "clear history" so that any
     * residual ciphertext anywhere becomes permanently unrecoverable. A new key
     * is transparently created on the next encrypt() call.
     */
    public void deleteKey() throws CryptoException {
        try {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            throw new CryptoException("Unable to delete key", e);
        }
    }

    private SecretKey getKey() throws CryptoException {
        try {
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (entry == null) {
                throw new CryptoException("Encryption key not found");
            }
            return entry.getSecretKey();
        } catch (CryptoException ce) {
            throw ce;
        } catch (Exception e) {
            throw new CryptoException("Unable to load key", e);
        }
    }

    private SecretKey getOrCreateKey() throws CryptoException {
        try {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                return getKey();
            }
            KeyGenerator keyGenerator =
                    KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    // Randomized encryption forces a unique IV per operation.
                    .setRandomizedEncryptionRequired(true)
                    .build();
            keyGenerator.init(spec);
            return keyGenerator.generateKey();
        } catch (CryptoException ce) {
            throw ce;
        } catch (Exception e) {
            throw new CryptoException("Unable to create key", e);
        }
    }

    /** Checked exception so crypto failures are handled explicitly, not swallowed. */
    public static final class CryptoException extends Exception {
        public CryptoException(String message) {
            super(message);
        }

        public CryptoException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

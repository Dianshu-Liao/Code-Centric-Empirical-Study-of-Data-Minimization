package com.example.secureprofile;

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
import java.util.Arrays;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMember;
import javax.crypto.spec.IvParameterSpec;

/**
 * CryptoManager – hardware-backed AES-256-GCM encryption using AndroidKeyStore.
 *
 * Keys are stored in the hardware-backed keystore and never exposed to
 * application memory or storage. Each key is scoped to a single purpose.
 */
public class CryptoManager {

    private static final String TAG = "CryptoManager";

    /** AndroidKeyStore provider name. */
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";

    /** AES-GCM: authenticated encryption providing both confidentiality and integrity. */
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    /** GCM tag length in bits. */
    private static final int GCM_TAG_LENGTH_BITS = 128;

    /** GCM IV (nonce) length in bytes. */
    private static final int GCM_IV_LENGTH_BYTES = 12;

    // ---- Scoped key aliases: one per purpose, never reused ----

    /** Key alias for encrypting authentication tokens. */
    private final String keyAlias;

    /**
     * @param keyAlias unique, narrowly scoped key alias (e.g. "auth_token_key", "profile_key")
     */
    public CryptoManager(String keyAlias) {
        this.keyAlias = keyAlias;
    }

    /**
     * Generates a new AES-256 key in AndroidKeyStore if one does not already exist.
     * The key is bound to the device and never leaves the secure hardware.
     */
    public void generateKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);

            if (keyStore.containsAlias(keyAlias)) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Key already exists for alias: " + keyAlias);
                }
                return;
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Generated new AES-256 key for alias: " + keyAlias);
            }

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException | KeyStoreException
                | CertificateException | IOException e) {
            Log.e(TAG, "Failed to generate key for alias: " + keyAlias, e);
            throw new RuntimeException("Key generation failed", e);
        }
    }

    /**
     * Encrypts plaintext using AES-256-GCM.
     *
     * The output format is: [IV (12 bytes)] + [ciphertext + GCM tag].
     *
     * @param plaintext the data to encrypt (must not be null)
     * @return encrypted bytes with IV prepended
     */
    public byte[] encrypt(byte[] plaintext) {
        if (plaintext == null || plaintext.length == 0) {
            throw new IllegalArgumentException("plaintext must not be null or empty");
        }

        try {
            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            if (iv == null || iv.length != GCM_IV_LENGTH_BYTES) {
                throw new IllegalStateException("Unexpected IV length from cipher");
            }

            byte[] ciphertext = cipher.doFinal(plaintext);

            // Prepend IV to ciphertext for storage
            byte[] result = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);

            return result;

        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | IllegalBlockSizeException
                | BadPaddingException e) {
            Log.e(TAG, "Encryption failed", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Encrypts a string, returning the result as a Base64-encoded string.
     */
    public String encryptString(String plaintext) {
        byte[] encrypted = encrypt(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP);
    }

    /**
     * Decrypts data that was encrypted with {@link #encrypt(byte[])}.
     *
     * @param encryptedData IV (12 bytes) followed by ciphertext + GCM tag
     * @return decrypted plaintext
     */
    public byte[] decrypt(byte[] encryptedData) {
        if (encryptedData == null || encryptedData.length <= GCM_IV_LENGTH_BYTES) {
            throw new IllegalArgumentException("Invalid encrypted data");
        }

        try {
            // Extract IV from the beginning
            byte[] iv = Arrays.copyOfRange(encryptedData, 0, GCM_IV_LENGTH_BYTES);
            byte[] ciphertext = Arrays.copyOfRange(encryptedData, GCM_IV_LENGTH_BYTES, encryptedData.length);

            SecretKey key = getSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMember(GCM_TAG_LENGTH_BITS, iv));

            return cipher.doFinal(ciphertext);

        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                | InvalidKeyException | InvalidAlgorithmParameterException
                | IllegalBlockSizeException | BadPaddingException e) {
            Log.e(TAG, "Decryption failed", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Decrypts a Base64-encoded ciphertext (produced by {@link #encryptString(String)})
     * back to the original string.
     */
    public String decryptString(String encryptedBase64) {
        byte[] encrypted = android.util.Base64.decode(encryptedBase64, android.util.Base64.NO_WRAP);
        return new String(decrypt(encrypted), java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * Deletes the key from AndroidKeyStore. Call on logout or credential reset.
     */
    public void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            keyStore.deleteEntry(keyAlias);

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Deleted key for alias: " + keyAlias);
            }

        } catch (KeyStoreException | CertificateException
                | IOException | NoSuchAlgorithmException e) {
            Log.e(TAG, "Failed to delete key for alias: " + keyAlias, e);
        }
    }

    /**
     * Retrieves the secret key from AndroidKeyStore.
     */
    private SecretKey getSecretKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            return (SecretKey) keyStore.getKey(keyAlias, null);
        } catch (KeyStoreException | CertificateException
                | IOException | NoSuchAlgorithmException
                | UnrecoverableKeyException e) {
            Log.e(TAG, "Failed to retrieve key from keystore", e);
            throw new RuntimeException("Key retrieval failed", e);
        }
    }
}

package com.notesapp.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages encryption/decryption using AndroidKeyStore-backed AES-256-GCM keys.
 * Keys never leave the hardware-backed keystore.
 * Each key is narrowly scoped to the note-content encryption purpose.
 */
public final class CryptoManager {
    private static final String TAG = "CryptoManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "notes_content_encryption_key";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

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
     * Initializes the AES-256-GCM key in AndroidKeyStore if not already present.
     * The key is bound to this app only and cannot be extracted.
     */
    public void initKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        try {
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                return;
            }
        } catch (IOException e) {
            // Keystore load failure — guarded log
            if (Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Keystore load issue, regenerating key.", e);
            }
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build();

        keyGenerator.init(spec);
        keyGenerator.generateKey();
    }

    /**
     * Encrypts plaintext using AES-256-GCM with a random IV.
     * Returns IV + ciphertext concatenated.
     */
    public byte[] encrypt(byte[] plaintext) throws GeneralSecurityException, IOException {
        SecretKey key = getKey();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] iv = cipher.getIV();
        if (iv == null) {
            // Generate random IV when cipher didn't provide one
            iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        baos.write(iv);
        try (CipherOutputStream cos = new CipherOutputStream(baos, cipher)) {
            cos.write(plaintext);
        }

        return baos.toByteArray();
    }

    /**
     * Decrypts ciphertext produced by encrypt().
     * Expects the first 12 bytes to be the IV.
     */
    public byte[] decrypt(byte[] ciphertext) throws GeneralSecurityException, IOException {
        if (ciphertext == null || ciphertext.length < GCM_IV_LENGTH) {
            throw new IllegalArgumentException("Invalid ciphertext");
        }

        SecretKey key = getKey();

        byte[] iv = new byte[GCM_IV_LENGTH];
        System.arraycopy(ciphertext, 0, iv, 0, GCM_IV_LENGTH);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

        ByteArrayInputStream bais = new ByteArrayInputStream(
            ciphertext, GCM_IV_LENGTH, ciphertext.length - GCM_IV_LENGTH);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (CipherInputStream cis = new CipherInputStream(bais, cipher)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = cis.read(buffer)) != -1) {
                baos.write(buffer, 0, read);
            }
        }

        return baos.toByteArray();
    }

    /**
     * Removes the key from the keystore. Call on logout/credential reset.
     */
    public void removeKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            if (Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Key removal failed", e);
            }
        }
    }

    private SecretKey getKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }
}

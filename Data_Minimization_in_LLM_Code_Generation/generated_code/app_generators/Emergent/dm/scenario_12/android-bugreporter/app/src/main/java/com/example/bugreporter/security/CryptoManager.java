package com.example.bugreporter.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Authenticated encryption helper backed by the hardware {@code AndroidKeyStore}.
 *
 * <p>Compliance notes:</p>
 * <ul>
 *   <li>Uses AES-256 in <b>GCM</b> (authenticated encryption) — never ECB/CBC,
 *       never DES/3DES.</li>
 *   <li>The key lives in {@code AndroidKeyStore}; raw key material is never
 *       exposed to app memory or storage and is never hardcoded.</li>
 *   <li>The key has a single, narrowly-scoped purpose: encrypting the local
 *       draft. It is not reused for any other functionality.</li>
 *   <li>A fresh random IV is enforced per operation
 *       ({@code setRandomizedEncryptionRequired(true)}).</li>
 *   <li>{@link #deleteKey()} invalidates the key on logout / reset events.</li>
 * </ul>
 */
public final class CryptoManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "bugreporter_draft_key_v1";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    private CryptoManager() {
    }

    private static SecretKey getOrCreateKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);

        KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    /** Returns {@code IV || ciphertext(+tag)}. */
    public static byte[] encrypt(byte[] plaintext) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        byte[] ciphertext = cipher.doFinal(plaintext);
        return ByteBuffer.allocate(iv.length + ciphertext.length)
                .put(iv)
                .put(ciphertext)
                .array();
    }

    /** Reverses {@link #encrypt(byte[])}; throws if the tag fails verification. */
    public static byte[] decrypt(byte[] ivAndCiphertext)
            throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, ivAndCiphertext, 0, IV_LENGTH);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec);
        return cipher.doFinal(ivAndCiphertext, IV_LENGTH, ivAndCiphertext.length - IV_LENGTH);
    }

    /** Removes the key material (call on logout / account deletion / reset). */
    public static void deleteKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }
    }
}

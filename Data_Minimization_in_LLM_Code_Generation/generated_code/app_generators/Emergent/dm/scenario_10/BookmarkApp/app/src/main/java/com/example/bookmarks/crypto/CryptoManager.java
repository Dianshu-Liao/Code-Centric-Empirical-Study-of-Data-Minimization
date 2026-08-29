package com.example.bookmarks.crypto;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * DATA MINIMIZATION / KEY MANAGEMENT:
 * - Uses AES-256 in GCM (authenticated encryption) — never ECB/CBC, never DES/3DES.
 * - The key lives ONLY in the AndroidKeyStore (hardware-backed when available);
 *   raw key material is never exposed to app memory, storage, or backups.
 * - The key is narrowly scoped: it is used solely to encrypt bookmark fields at rest.
 * - A fresh random IV is generated per encryption and prepended to the ciphertext.
 * - The key can be invalidated on logout/reset via {@link #deleteKey()}.
 */
public final class CryptoManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "bookmarks_db_key";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null)).getSecretKey();
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    /** Encrypts plaintext, returning Base64(iv || ciphertext+tag). */
    public String encrypt(String plaintext) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        byte[] out = new byte[iv.length + ct.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(ct, 0, out, iv.length, ct.length);
        return Base64.encodeToString(out, Base64.NO_WRAP);
    }

    /** Reverses {@link #encrypt(String)}. Integrity is verified by GCM. */
    public String decrypt(String encoded) throws Exception {
        byte[] in = Base64.decode(encoded, Base64.NO_WRAP);
        byte[] iv = new byte[IV_BYTES];
        System.arraycopy(in, 0, iv, 0, IV_BYTES);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] pt = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
        return new String(pt, StandardCharsets.UTF_8);
    }

    /** Removes the key when no longer needed (logout / account deletion). */
    public void deleteKey() {
        try {
            KeyStore ks = KeyStore.getInstance(KEYSTORE);
            ks.load(null);
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception ignored) {
            // Nothing recoverable; never surface key material in logs.
        }
    }
}

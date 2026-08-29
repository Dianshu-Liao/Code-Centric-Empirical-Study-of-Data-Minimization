package com.bugreporter.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.bugreporter.util.LogUtils;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Provides AES‑256‑GCM encryption / decryption backed by {@code AndroidKeyStore}.
 * <p>
 * <b>Key material never leaves the hardware‑backed keystore</b> — no keys
 * are stored in application‑accessible storage or hardcoded in source.
 * <p>
 * Each key is scoped to a single purpose ({@code "db_encryption_key"}) and is
 * never reused across functionalities.
 */
public final class CryptoManager {

    private static final String TAG = "CryptoManager";
    private static final String KEY_ALIAS = "bugreporter_db_encryption_key";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    private SecretKey secretKey;

    public CryptoManager() {
        try {
            this.secretKey = getOrCreateKey();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialise CryptoManager", e);
        }
    }

    /**
     * Encrypts {@code plaintext} and returns a Base64‑encoded string containing
     * the 12‑byte IV followed by the ciphertext + GCM tag.
     */
    public String encrypt(String plaintext) {
        if (plaintext == null) return null;
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Prepend IV to ciphertext for decryption
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            if (LogUtils.isDebug()) {
                LogUtils.e(TAG, "encrypt failed", e);
            }
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts a value previously produced by {@link #encrypt(String)}.
     */
    public String decrypt(String encoded) {
        if (encoded == null) return null;
        try {
            byte[] combined = Base64.decode(encoded, Base64.NO_WRAP);

            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(combined, GCM_IV_LENGTH_BYTES, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            if (LogUtils.isDebug()) {
                LogUtils.e(TAG, "decrypt failed", e);
            }
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Deletes the key from AndroidKeyStore — called on logout / credential reset.
     */
    public void deleteKey() {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);
            ks.deleteEntry(KEY_ALIAS);
            secretKey = null;
            if (LogUtils.isDebug()) {
                LogUtils.d(TAG, "key deleted from keystore");
            }
        } catch (Exception e) {
            if (LogUtils.isDebug()) {
                LogUtils.w(TAG, "deleteKey failed", e);
            }
        }
    }

    // ---------- private ----------

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);

        if (ks.containsAlias(KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null)).getSecretKey();
        }

        KeyGenerator kg = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        kg.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build());
        return kg.generateKey();
    }
}

package com.example.financedashboard.crypto;

import android.util.Base64;

import java.nio.charset.StandardCharsets;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * AES-256-GCM authenticated encryption for data at rest.
 * - Transformation is strictly AES/GCM/NoPadding (confidentiality + integrity).
 * - A fresh random IV/nonce is generated per encryption by the platform cipher and
 *   stored alongside the ciphertext; nonces are never reused.
 * - Keys are always sourced from the AndroidKeyStore; raw key bytes are never handled.
 */
public final class CryptoManager {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    private CryptoManager() { }

    /** Encrypt with the data-at-rest key. Returns Base64(iv || ciphertext||tag). */
    public static String encrypt(String plaintext) throws Exception {
        SecretKey key = KeystoreHelper.getOrCreateDataKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] iv = cipher.getIV();
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] combined = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
        return Base64.encodeToString(combined, Base64.NO_WRAP);
    }

    /** Decrypt a value produced by {@link #encrypt}. */
    public static String decrypt(String stored) throws Exception {
        SecretKey key = KeystoreHelper.getOrCreateDataKey();
        byte[] combined = Base64.decode(stored, Base64.NO_WRAP);

        byte[] iv = new byte[IV_LENGTH];
        byte[] ciphertext = new byte[combined.length - IV_LENGTH];
        System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
        System.arraycopy(combined, IV_LENGTH, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    /**
     * Build a Cipher bound to the biometric-gated session key, to be wrapped in a
     * BiometricPrompt.CryptoObject so the key becomes usable only after live
     * user verification.
     */
    public static Cipher newSessionEncryptCipher() throws Exception {
        SecretKey key = KeystoreHelper.getOrCreateSessionKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return cipher;
    }
}

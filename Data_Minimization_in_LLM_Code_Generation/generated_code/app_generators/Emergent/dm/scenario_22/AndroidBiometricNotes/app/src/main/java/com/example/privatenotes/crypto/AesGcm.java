package com.example.privatenotes.crypto;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Stateless AES-256-GCM helper used to encrypt/decrypt individual note fields
 * with the in-memory data-encryption-key (DEK).
 *
 * Compliance notes:
 *  - Authenticated encryption only (GCM); the 128-bit tag guarantees integrity
 *    so tampered ciphertext fails to decrypt.
 *  - A fresh random 12-byte IV/nonce is generated per field and stored with the
 *    ciphertext - IVs are never reused.
 */
public final class AesGcm {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_IV_BYTES = 12;

    private AesGcm() {}

    /** Container for an IV + ciphertext pair. */
    public static final class Sealed {
        public final byte[] iv;
        public final byte[] ciphertext;

        public Sealed(byte[] iv, byte[] ciphertext) {
            this.iv = iv;
            this.ciphertext = ciphertext;
        }
    }

    public static Sealed encrypt(byte[] keyBytes, byte[] plaintext) throws Exception {
        byte[] iv = new byte[GCM_IV_BYTES];
        new SecureRandom().nextBytes(iv);

        SecretKey key = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new Sealed(iv, cipher.doFinal(plaintext));
    }

    public static byte[] decrypt(byte[] keyBytes, byte[] iv, byte[] ciphertext) throws Exception {
        SecretKey key = new SecretKeySpec(keyBytes, "AES");
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher.doFinal(ciphertext);
    }
}

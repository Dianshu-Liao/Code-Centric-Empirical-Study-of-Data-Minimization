package com.example.taskmanager.data;

import android.util.Base64;

import com.example.taskmanager.security.Session;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Field-level encryption for sensitive task columns (title, notes) using the
 * in-session DEK. Uses AES-256-GCM with a fresh 12-byte nonce per value; the
 * nonce is prefixed to the ciphertext and the whole thing is Base64-encoded for
 * storage. GCM provides confidentiality AND integrity (authenticated encryption).
 */
public final class DataCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private DataCipher() {}

    public static String encrypt(String plaintext) {
        SecretKey dek = requireKey();
        if (plaintext == null) plaintext = "";
        try {
            byte[] iv = new byte[IV_BYTES];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, dek, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] out = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(ct, 0, out, iv.length, ct.length);
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    public static String decrypt(String stored) {
        if (stored == null || stored.isEmpty()) return "";
        SecretKey dek = requireKey();
        try {
            byte[] raw = Base64.decode(stored, Base64.NO_WRAP);
            byte[] iv = new byte[IV_BYTES];
            System.arraycopy(raw, 0, iv, 0, IV_BYTES);
            byte[] ct = new byte[raw.length - IV_BYTES];
            System.arraycopy(raw, IV_BYTES, ct, 0, ct.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, dek, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            // Integrity failure or corrupt data: fail closed, never leak raw bytes.
            return "";
        }
    }

    private static SecretKey requireKey() {
        SecretKey dek = Session.getDek();
        if (dek == null) {
            throw new IllegalStateException("Vault is locked");
        }
        return dek;
    }
}

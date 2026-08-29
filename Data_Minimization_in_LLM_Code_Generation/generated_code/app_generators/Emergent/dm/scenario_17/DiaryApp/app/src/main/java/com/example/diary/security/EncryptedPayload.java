package com.example.diary.security;

import android.util.Base64;

/**
 * Holder for an AES-GCM encryption result: the ciphertext and the per-operation IV
 * (nonce). Both are stored Base64-encoded in the database.
 */
public final class EncryptedPayload {

    private final byte[] ciphertext;
    private final byte[] iv;

    public EncryptedPayload(byte[] ciphertext, byte[] iv) {
        this.ciphertext = ciphertext;
        this.iv = iv;
    }

    public byte[] ciphertext() {
        return ciphertext;
    }

    public byte[] iv() {
        return iv;
    }

    public String ciphertextBase64() {
        return Base64.encodeToString(ciphertext, Base64.NO_WRAP);
    }

    public String ivBase64() {
        return Base64.encodeToString(iv, Base64.NO_WRAP);
    }

    public static byte[] decodeBase64(String value) {
        return Base64.decode(value, Base64.NO_WRAP);
    }
}

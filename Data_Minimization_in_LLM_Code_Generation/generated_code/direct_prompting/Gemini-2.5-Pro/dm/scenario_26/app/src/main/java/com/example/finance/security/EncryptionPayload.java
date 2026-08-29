package com.example.finance.security;

// Helper class to bundle ciphertext and initialization vector (IV) together.
public class EncryptionPayload {
    private final byte[] ciphertext;
    private final byte[] iv;

    public EncryptionPayload(byte[] ciphertext, byte[] iv) {
        this.ciphertext = ciphertext;
        this.iv = iv;
    }

    public byte[] getCiphertext() {
        return ciphertext;
    }

    public byte[] getIv() {
        return iv;
    }
}

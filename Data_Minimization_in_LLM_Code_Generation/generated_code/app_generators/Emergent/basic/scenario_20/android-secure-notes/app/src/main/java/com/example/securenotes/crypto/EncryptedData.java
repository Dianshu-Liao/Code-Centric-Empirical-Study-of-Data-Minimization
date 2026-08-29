package com.example.securenotes.crypto;

/**
 * Immutable holder for an encrypted payload. Both fields are Base64 encoded
 * strings so they can be safely persisted to SQLite as TEXT.
 */
public final class EncryptedData {

    private final String cipherText;
    private final String iv;

    public EncryptedData(String cipherText, String iv) {
        this.cipherText = cipherText;
        this.iv = iv;
    }

    public String getCipherText() {
        return cipherText;
    }

    public String getIv() {
        return iv;
    }
}

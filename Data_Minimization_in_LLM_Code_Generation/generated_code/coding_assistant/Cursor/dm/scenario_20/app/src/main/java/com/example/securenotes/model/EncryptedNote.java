package com.example.securenotes.model;

public class EncryptedNote {
    private final long id;
    private final byte[] iv;
    private final byte[] ciphertext;
    private final long createdAtEpochMs;
    private final long expiresAtEpochMs;

    public EncryptedNote(long id, byte[] iv, byte[] ciphertext, long createdAtEpochMs, long expiresAtEpochMs) {
        this.id = id;
        this.iv = iv;
        this.ciphertext = ciphertext;
        this.createdAtEpochMs = createdAtEpochMs;
        this.expiresAtEpochMs = expiresAtEpochMs;
    }

    public long getId() {
        return id;
    }

    public byte[] getIv() {
        return iv;
    }

    public byte[] getCiphertext() {
        return ciphertext;
    }

    public long getCreatedAtEpochMs() {
        return createdAtEpochMs;
    }

    public long getExpiresAtEpochMs() {
        return expiresAtEpochMs;
    }
}

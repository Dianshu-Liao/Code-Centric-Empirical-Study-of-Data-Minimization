package com.example.profilesync.data.model;

/** Raw encrypted record read from SQLite (ciphertext + the IV needed to decrypt it). */
public final class EncryptedRecord {

    public final byte[] iv;
    public final byte[] payload;
    public final long expiresAt;

    public EncryptedRecord(byte[] iv, byte[] payload, long expiresAt) {
        this.iv = iv;
        this.payload = payload;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAt;
    }
}

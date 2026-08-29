package com.securenotes.app;

import java.util.UUID;

/**
 * Immutable data class representing a single encrypted note.
 * Includes a creation timestamp for time-based retention enforcement.
 */
public final class Note {

    private final String id;
    private final byte[] encryptedData;
    private final byte[] iv;          // Initialisation vector for AES-GCM
    private final long createdAtEpochMs;
    private final long expiresAtEpochMs; // 0 = no expiry

    private Note(Builder builder) {
        this.id = builder.id;
        this.encryptedData = builder.encryptedData;
        this.iv = builder.iv;
        this.createdAtEpochMs = builder.createdAtEpochMs;
        this.expiresAtEpochMs = builder.expiresAtEpochMs;
    }

    public String getId()                  { return id; }
    public byte[] getEncryptedData()       { return encryptedData; }
    public byte[] getIv()                  { return iv; }
    public long getCreatedAtEpochMs()      { return createdAtEpochMs; }
    public long getExpiresAtEpochMs()      { return expiresAtEpochMs; }

    public boolean isExpired() {
        if (expiresAtEpochMs <= 0) return false;
        return System.currentTimeMillis() > expiresAtEpochMs;
    }

    public static final class Builder {
        private String id;
        private byte[] encryptedData;
        private byte[] iv;
        private long createdAtEpochMs;
        private long expiresAtEpochMs;

        public Builder() {
            this.id = UUID.randomUUID().toString();
            this.createdAtEpochMs = System.currentTimeMillis();
            this.expiresAtEpochMs = 0;
        }

        public Builder id(String id)                              { this.id = id; return this; }
        public Builder encryptedData(byte[] encryptedData)        { this.encryptedData = encryptedData; return this; }
        public Builder iv(byte[] iv)                              { this.iv = iv; return this; }
        public Builder createdAtEpochMs(long createdAtEpochMs)    { this.createdAtEpochMs = createdAtEpochMs; return this; }
        public Builder expiresAtEpochMs(long expiresAtEpochMs)    { this.expiresAtEpochMs = expiresAtEpochMs; return this; }

        public Note build() {
            if (encryptedData == null || iv == null) {
                throw new IllegalStateException("encryptedData and iv are required");
            }
            return new Note(this);
        }
    }
}

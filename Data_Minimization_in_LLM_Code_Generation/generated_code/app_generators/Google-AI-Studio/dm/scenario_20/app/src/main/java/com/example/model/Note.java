package com.example.model;

/**
 * Model class representing an encrypted note entry in storage.
 */
public class Note {
    private final long id;
    private final String title;
    private final byte[] encryptedContent;
    private final byte[] iv;
    private final long createdAt;
    private final long expiresAt;

    public Note(long id, String title, byte[] encryptedContent, byte[] iv, long createdAt, long expiresAt) {
        this.id = id;
        this.title = title;
        this.encryptedContent = encryptedContent;
        this.iv = iv;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public byte[] getEncryptedContent() {
        return encryptedContent;
    }

    public byte[] getIv() {
        return iv;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }
}

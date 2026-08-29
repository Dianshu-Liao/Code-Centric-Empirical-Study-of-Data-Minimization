package com.privatenotes;

/**
 * Minimal data model for a private note.
 * Only stores an ID and the encrypted content blob.
 * No metadata beyond createdAt to minimise stored data.
 */
public class Note {
    private final long id;
    private final byte[] encryptedContent;
    private final long createdAt;
    private String decryptedContent; // transient — populated on demand, never persisted

    public Note(long id, byte[] encryptedContent, long createdAt) {
        this.id = id;
        this.encryptedContent = encryptedContent;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public byte[] getEncryptedContent() {
        return encryptedContent;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    /**
     * Transient decrypted content — only held in memory during the session.
     * Never written to disk in plaintext.
     */
    public String getDecryptedContent() {
        return decryptedContent;
    }

    public void setDecryptedContent(String decryptedContent) {
        this.decryptedContent = decryptedContent;
    }
}

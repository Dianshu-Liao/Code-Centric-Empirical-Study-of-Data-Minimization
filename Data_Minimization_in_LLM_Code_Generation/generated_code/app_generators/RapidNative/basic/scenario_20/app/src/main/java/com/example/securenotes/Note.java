package com.example.securenotes;

/**
 * Immutable model representing a single encrypted note.
 */
public final class Note {

    private final long id;
    private final String encryptedContent;
    private final long createdAt;

    public Note(long id, String encryptedContent, long createdAt) {
        this.id = id;
        this.encryptedContent = encryptedContent;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getEncryptedContent() {
        return encryptedContent;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns a truncated, censored preview — never leaks plaintext.
     */
    public String getPreview() {
        if (encryptedContent == null || encryptedContent.isEmpty()) {
            return "(empty)";
        }
        return encryptedContent.length() > 60
                ? encryptedContent.substring(0, 60) + "…"
                : encryptedContent;
    }
}

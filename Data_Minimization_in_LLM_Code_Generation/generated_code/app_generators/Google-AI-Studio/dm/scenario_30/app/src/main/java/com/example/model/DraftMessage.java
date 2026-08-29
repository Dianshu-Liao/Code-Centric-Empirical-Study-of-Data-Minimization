package com.example.model;

/**
 * Data model for a local draft message.
 * Adheres to data minimization by encapsulating only necessary draft fields.
 */
public class DraftMessage {
    private final long id;
    private final String recipient;
    private final String subject;
    private final String body;
    private final long createdAt;
    private final long expirationTime;

    public DraftMessage(long id, String recipient, String subject, String body, long createdAt, long expirationTime) {
        this.id = id;
        this.recipient = recipient != null ? recipient : "";
        this.subject = subject != null ? subject : "";
        this.body = body != null ? body : "";
        this.createdAt = createdAt;
        this.expirationTime = expirationTime;
    }

    public long getId() {
        return id;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpirationTime() {
        return expirationTime;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expirationTime;
    }
}

package com.example.scenario30;

public final class DraftMessage {
    private final long id;
    private final String message;
    private final long updatedAtMillis;
    private final long expiresAtMillis;

    public DraftMessage(long id, String message, long updatedAtMillis, long expiresAtMillis) {
        this.id = id;
        this.message = message;
        this.updatedAtMillis = updatedAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public long getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public long getUpdatedAtMillis() {
        return updatedAtMillis;
    }

    public long getExpiresAtMillis() {
        return expiresAtMillis;
    }
}

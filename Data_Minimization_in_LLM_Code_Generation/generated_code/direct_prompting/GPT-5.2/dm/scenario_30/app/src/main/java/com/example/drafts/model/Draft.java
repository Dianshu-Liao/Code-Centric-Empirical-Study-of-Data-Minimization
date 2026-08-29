package com.example.drafts.model;

public final class Draft {
    public final long id;
    public final String message;
    public final long createdAtEpochMs;
    public final long expiresAtEpochMs;

    public Draft(long id, String message, long createdAtEpochMs, long expiresAtEpochMs) {
        this.id = id;
        this.message = message;
        this.createdAtEpochMs = createdAtEpochMs;
        this.expiresAtEpochMs = expiresAtEpochMs;
    }
}

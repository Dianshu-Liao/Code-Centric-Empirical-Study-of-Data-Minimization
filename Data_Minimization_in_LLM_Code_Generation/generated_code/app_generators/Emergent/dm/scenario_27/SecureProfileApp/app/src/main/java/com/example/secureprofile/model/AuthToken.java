package com.example.secureprofile.model;

/**
 * A short-lived, task-scoped authentication token with an absolute expiry.
 */
public final class AuthToken {

    private final String value;
    private final long expiresAtEpochMillis;

    public AuthToken(String value, long expiresAtEpochMillis) {
        this.value = value;
        this.expiresAtEpochMillis = expiresAtEpochMillis;
    }

    public String getValue() {
        return value;
    }

    public long getExpiresAtEpochMillis() {
        return expiresAtEpochMillis;
    }

    /** Time-based expiry check for locally cached tokens. */
    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAtEpochMillis;
    }
}

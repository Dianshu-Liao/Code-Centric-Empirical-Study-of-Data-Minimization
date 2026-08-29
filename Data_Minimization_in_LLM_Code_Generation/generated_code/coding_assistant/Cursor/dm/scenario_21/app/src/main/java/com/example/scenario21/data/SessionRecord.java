package com.example.scenario21.data;

public final class SessionRecord {
    private final long id;
    private final String username;
    private final String accessToken;
    private final long issuedAt;
    private final long expiresAt;

    public SessionRecord(long id, String username, String accessToken, long issuedAt, long expiresAt) {
        this.id = id;
        this.username = username;
        this.accessToken = accessToken;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public long getIssuedAt() {
        return issuedAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(long now) {
        return now >= expiresAt;
    }
}

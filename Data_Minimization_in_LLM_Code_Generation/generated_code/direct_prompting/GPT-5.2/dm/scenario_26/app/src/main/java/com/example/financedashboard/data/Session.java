package com.example.financedashboard.data;

public final class Session {
    public final long id;
    public final String token;
    public final long createdAtMillis;
    public final long expiresAtMillis;

    public Session(long id, String token, long createdAtMillis, long expiresAtMillis) {
        this.id = id;
        this.token = token;
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public Session(String token, long createdAtMillis, long expiresAtMillis) {
        this(0L, token, createdAtMillis, expiresAtMillis);
    }
}

package com.example.profilecloudsync.session;

import java.util.UUID;

public class SessionManager {
    private static final long TOKEN_TTL_MS = 10 * 60 * 1000L;
    private String token;
    private long expiresAtMs;

    public synchronized String getValidToken() {
        long now = System.currentTimeMillis();
        if (token == null || now >= expiresAtMs) {
            token = UUID.randomUUID().toString();
            expiresAtMs = now + TOKEN_TTL_MS;
        }
        return token;
    }

    public synchronized void clear() {
        token = null;
        expiresAtMs = 0L;
    }
}

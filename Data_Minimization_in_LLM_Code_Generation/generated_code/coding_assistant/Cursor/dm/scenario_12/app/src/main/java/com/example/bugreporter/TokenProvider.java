package com.example.bugreporter;

import androidx.annotation.NonNull;

import java.util.UUID;

public class TokenProvider {

    private static final long TOKEN_TTL_MS = 5L * 60L * 1000L;

    private String cachedToken;
    private long expiresAtEpochMs;

    @NonNull
    public synchronized String getShortLivedToken() {
        long now = System.currentTimeMillis();
        if (cachedToken == null || now >= expiresAtEpochMs) {
            cachedToken = UUID.randomUUID().toString();
            expiresAtEpochMs = now + TOKEN_TTL_MS;
        }
        return cachedToken;
    }

    public synchronized void clear() {
        cachedToken = null;
        expiresAtEpochMs = 0L;
    }
}

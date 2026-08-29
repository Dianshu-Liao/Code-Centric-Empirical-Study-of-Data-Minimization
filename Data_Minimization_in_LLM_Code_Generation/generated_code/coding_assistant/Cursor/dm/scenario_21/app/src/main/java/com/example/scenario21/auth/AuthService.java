package com.example.scenario21.auth;

import android.util.Base64;

import com.example.scenario21.data.SessionRecord;

import java.security.SecureRandom;

public final class AuthService {
    private static final long TOKEN_TTL_MILLIS = 5 * 60 * 1000L;
    private final SecureRandom secureRandom = new SecureRandom();

    public SessionRecord login(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        long now = System.currentTimeMillis();
        long expiresAt = now + TOKEN_TTL_MILLIS;
        String accessToken = generateShortLivedToken();
        return new SessionRecord(0L, username.trim(), accessToken, now, expiresAt);
    }

    private String generateShortLivedToken() {
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        return Base64.encodeToString(random, Base64.NO_WRAP);
    }
}

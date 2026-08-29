package com.example.sessionvault;

import java.util.UUID;

public class AuthService {
    private static final long SESSION_TTL_MILLIS = 30L * 60L * 1000L;

    public UserSession login(String username, String password) {
        if (username == null || password == null) {
            return null;
        }

        String trimmedUser = username.trim();
        if (trimmedUser.isEmpty() || password.length() < 8) {
            return null;
        }

        // Mock authentication rule for local demo.
        if (!"demo".equalsIgnoreCase(trimmedUser) || !"Pass1234!".equals(password)) {
            return null;
        }

        long now = System.currentTimeMillis();
        String token = "sess_" + UUID.randomUUID();
        return new UserSession(trimmedUser, token, now, now + SESSION_TTL_MILLIS);
    }
}

package com.example;

import java.util.Locale;

/**
 * Model representing user profile details and authentication tokens.
 * Data Minimization Compliance: Holds only strictly required fields with expiry timestamp.
 */
public class UserProfile {
    private final String username;
    private final String email;
    private final String role;
    private final String authToken;
    private final long createdAtMillis;
    private final long expiryDurationMillis;

    public UserProfile(String username, String email, String role, String authToken, long createdAtMillis, long expiryDurationMillis) {
        this.username = username != null ? username.trim() : "";
        this.email = email != null ? email.trim() : "";
        this.role = role != null ? role.trim() : "";
        this.authToken = authToken != null ? authToken.trim() : "";
        this.createdAtMillis = createdAtMillis;
        this.expiryDurationMillis = expiryDurationMillis;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getAuthToken() {
        return authToken;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public long getExpiryDurationMillis() {
        return expiryDurationMillis;
    }

    /**
     * Checks if the locally stored authentication token has expired.
     */
    public boolean isExpired() {
        if (expiryDurationMillis <= 0) return false;
        long elapsed = System.currentTimeMillis() - createdAtMillis;
        return elapsed >= expiryDurationMillis;
    }

    /**
     * Returns remaining validity time in seconds.
     */
    public long getRemainingTimeSeconds() {
        if (expiryDurationMillis <= 0) return Long.MAX_VALUE;
        long elapsed = System.currentTimeMillis() - createdAtMillis;
        long remaining = expiryDurationMillis - elapsed;
        return Math.max(0, remaining / 1000);
    }

    public String getFormattedRemainingTime() {
        long seconds = getRemainingTimeSeconds();
        if (isExpired()) {
            return "Expired";
        }
        long minutes = seconds / 60;
        long secs = seconds % 60;
        return String.format(Locale.US, "%d min %d sec", minutes, secs);
    }
}

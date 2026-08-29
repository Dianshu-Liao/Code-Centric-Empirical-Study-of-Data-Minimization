package com.example;

/**
 * Model representing stored login session data.
 */
public class CredentialSession {
    private final String username;
    private final String password;
    private final long timestamp;
    private final boolean autoLoginEnabled;

    public CredentialSession(String username, String password, long timestamp, boolean autoLoginEnabled) {
        this.username = username;
        this.password = password;
        this.timestamp = timestamp;
        this.autoLoginEnabled = autoLoginEnabled;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public boolean isAutoLoginEnabled() {
        return autoLoginEnabled;
    }
}

package com.example.sessionvault;

public class UserSession {
    private final String username;
    private final String accessToken;
    private final long loginTimeMillis;
    private final long expiresAtMillis;

    public UserSession(String username, String accessToken, long loginTimeMillis, long expiresAtMillis) {
        this.username = username;
        this.accessToken = accessToken;
        this.loginTimeMillis = loginTimeMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public String getUsername() {
        return username;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public long getLoginTimeMillis() {
        return loginTimeMillis;
    }

    public long getExpiresAtMillis() {
        return expiresAtMillis;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAtMillis;
    }
}

package com.example;

public class UserSession {
    private String username;
    private String userId;
    private String authToken;
    private long loginTimestamp;
    private long sessionDurationMillis;

    public UserSession(String username, String userId, String authToken, long loginTimestamp, long sessionDurationMillis) {
        this.username = username;
        this.userId = userId;
        this.authToken = authToken;
        this.loginTimestamp = loginTimestamp;
        this.sessionDurationMillis = sessionDurationMillis;
    }

    public String getUsername() {
        return username;
    }

    public String getUserId() {
        return userId;
    }

    public String getAuthToken() {
        return authToken;
    }

    public long getLoginTimestamp() {
        return loginTimestamp;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > (loginTimestamp + sessionDurationMillis);
    }
}

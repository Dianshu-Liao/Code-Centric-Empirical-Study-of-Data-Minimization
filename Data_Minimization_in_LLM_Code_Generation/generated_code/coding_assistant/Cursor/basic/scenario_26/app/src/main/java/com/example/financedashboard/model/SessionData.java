package com.example.financedashboard.model;

public class SessionData {
    private String userId;
    private String sessionToken;
    private long loginTimestamp;
    private boolean active;

    public SessionData() {
    }

    public SessionData(String userId, String sessionToken, long loginTimestamp, boolean active) {
        this.userId = userId;
        this.sessionToken = sessionToken;
        this.loginTimestamp = loginTimestamp;
        this.active = active;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public long getLoginTimestamp() {
        return loginTimestamp;
    }

    public void setLoginTimestamp(long loginTimestamp) {
        this.loginTimestamp = loginTimestamp;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

package com.example.financedashboard.model;

public class Session {
    private String sessionId;
    private long loginTime; // Stored as milliseconds since epoch
    private String authToken;

    public Session(String sessionId, long loginTime, String authToken) {
        this.sessionId = sessionId;
        this.loginTime = loginTime;
        this.authToken = authToken;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public long getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(long loginTime) {
        this.loginTime = loginTime;
    }

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }
}

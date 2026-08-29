package com.example;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "session_data")
public class SessionData {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String sessionId;
    private String userId;
    private String userRole;
    private long loginTimestamp;
    private long lastActiveTimestamp;
    private boolean isActive;

    public SessionData(String sessionId, String userId, String userRole, long loginTimestamp, long lastActiveTimestamp, boolean isActive) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.userRole = userRole;
        this.loginTimestamp = loginTimestamp;
        this.lastActiveTimestamp = lastActiveTimestamp;
        this.isActive = isActive;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public long getLoginTimestamp() {
        return loginTimestamp;
    }

    public void setLoginTimestamp(long loginTimestamp) {
        this.loginTimestamp = loginTimestamp;
    }

    public long getLastActiveTimestamp() {
        return lastActiveTimestamp;
    }

    public void setLastActiveTimestamp(long lastActiveTimestamp) {
        this.lastActiveTimestamp = lastActiveTimestamp;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}

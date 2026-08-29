package com.secureapp.model;

public class User {
    private final String userId;
    private final String email;
    private final String displayName;
    private final long lastLoginTimestamp;

    public User(String userId, String email, String displayName, long lastLoginTimestamp) {
        this.userId = userId;
        this.email = email;
        this.displayName = displayName;
        this.lastLoginTimestamp = lastLoginTimestamp;
    }

    public String getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public long getLastLoginTimestamp() { return lastLoginTimestamp; }
}

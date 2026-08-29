package com.example.scenario27.model;

public class UserProfile {
    private final String userId;
    private final String displayName;
    private final String email;
    private final long updatedAtEpochMillis;

    public UserProfile(String userId, String displayName, String email, long updatedAtEpochMillis) {
        this.userId = userId;
        this.displayName = displayName;
        this.email = email;
        this.updatedAtEpochMillis = updatedAtEpochMillis;
    }

    public String getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public long getUpdatedAtEpochMillis() {
        return updatedAtEpochMillis;
    }
}

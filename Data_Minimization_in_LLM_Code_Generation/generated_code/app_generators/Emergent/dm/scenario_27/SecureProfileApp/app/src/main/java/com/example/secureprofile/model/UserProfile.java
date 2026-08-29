package com.example.secureprofile.model;

/**
 * Immutable user profile. Holds only fields required for offline reuse.
 */
public final class UserProfile {

    private final String userId;
    private final String displayName;
    private final String email;

    public UserProfile(String userId, String displayName, String email) {
        this.userId = userId;
        this.displayName = displayName;
        this.email = email;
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
}

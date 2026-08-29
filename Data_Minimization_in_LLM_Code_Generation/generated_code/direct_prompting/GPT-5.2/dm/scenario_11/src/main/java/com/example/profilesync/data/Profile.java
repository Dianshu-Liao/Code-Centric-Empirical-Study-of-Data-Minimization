package com.example.profilesync.data;

public final class Profile {
    private final String displayName;
    private final String email;

    public Profile(String displayName, String email) {
        this.displayName = displayName;
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }
}

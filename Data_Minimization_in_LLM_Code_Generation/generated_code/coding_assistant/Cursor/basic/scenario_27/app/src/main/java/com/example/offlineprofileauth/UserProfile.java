package com.example.offlineprofileauth;

public class UserProfile {
    private final String name;
    private final String email;
    private final String authToken;
    private final long savedAtEpochMillis;

    public UserProfile(String name, String email, String authToken, long savedAtEpochMillis) {
        this.name = name;
        this.email = email;
        this.authToken = authToken;
        this.savedAtEpochMillis = savedAtEpochMillis;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getAuthToken() {
        return authToken;
    }

    public long getSavedAtEpochMillis() {
        return savedAtEpochMillis;
    }
}

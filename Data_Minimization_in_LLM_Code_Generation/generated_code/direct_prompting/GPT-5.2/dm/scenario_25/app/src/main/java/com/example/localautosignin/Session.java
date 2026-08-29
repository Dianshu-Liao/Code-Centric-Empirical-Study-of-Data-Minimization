package com.example.localautosignin;

public final class Session {
    private final String email;
    private final long savedAtMs;

    public Session(String email, long savedAtMs) {
        this.email = email;
        this.savedAtMs = savedAtMs;
    }

    public String getEmail() {
        return email;
    }

    public long getSavedAtMs() {
        return savedAtMs;
    }
}

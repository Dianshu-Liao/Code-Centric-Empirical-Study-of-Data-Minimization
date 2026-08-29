package com.example.offlineprofile.data;

public final class Profile {
    public final String displayName;
    public final String email;
    public final String accessToken;
    public final String refreshToken;
    public final long expiresAtEpochMs;

    public Profile(String displayName,
                   String email,
                   String accessToken,
                   String refreshToken,
                   long expiresAtEpochMs) {
        this.displayName = displayName;
        this.email = email;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAtEpochMs = expiresAtEpochMs;
    }

    public boolean isExpired(long nowMs) {
        return expiresAtEpochMs > 0 && nowMs >= expiresAtEpochMs;
    }
}

package com.example.offlineprofile.data;

public class AuthToken {
    public final String accessToken;
    public final String refreshToken;
    public final long savedAtEpochMs;

    public AuthToken(String accessToken, String refreshToken, long savedAtEpochMs) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.savedAtEpochMs = savedAtEpochMs;
    }
}

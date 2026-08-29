package com.example.profileapp.model;

import java.io.Serializable;

/**
 * Authentication tokens issued by the backend and stored securely on-device
 * so the user stays signed in across app launches (offline reuse).
 */
public class AuthToken implements Serializable {

    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresAtMillis;

    public AuthToken() {
        // Required for Gson deserialization.
    }

    public AuthToken(String accessToken, String refreshToken,
                     String tokenType, long expiresAtMillis) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.expiresAtMillis = expiresAtMillis;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresAtMillis() {
        return expiresAtMillis;
    }

    public void setExpiresAtMillis(long expiresAtMillis) {
        this.expiresAtMillis = expiresAtMillis;
    }

    /**
     * @return true when the access token has passed its expiry timestamp.
     */
    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAtMillis;
    }
}

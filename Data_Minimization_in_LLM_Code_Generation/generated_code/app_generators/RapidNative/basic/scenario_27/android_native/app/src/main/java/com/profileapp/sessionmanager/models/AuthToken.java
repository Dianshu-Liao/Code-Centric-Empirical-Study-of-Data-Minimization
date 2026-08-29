package com.profileapp.sessionmanager.models;

import com.google.gson.annotations.SerializedName;

public class AuthToken {

    @SerializedName("access_token")
    private String accessToken;

    @SerializedName("refresh_token")
    private String refreshToken;

    @SerializedName("token_type")
    private String tokenType;

    @SerializedName("expires_in")
    private long expiresIn;

    @SerializedName("issued_at")
    private long issuedAt;

    public AuthToken() {
        this.issuedAt = System.currentTimeMillis();
    }

    public AuthToken(String accessToken, String refreshToken, String tokenType, long expiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.issuedAt = System.currentTimeMillis();
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }
    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }
    public long getIssuedAt() { return issuedAt; }
    public void setIssuedAt(long issuedAt) { this.issuedAt = issuedAt; }

    public boolean isExpired() {
        return System.currentTimeMillis() > (issuedAt + (expiresIn * 1000));
    }

    public String getBearerToken() {
        if (tokenType != null && !tokenType.isEmpty()) {
            return tokenType + " " + accessToken;
        }
        return "Bearer " + accessToken;
    }
}

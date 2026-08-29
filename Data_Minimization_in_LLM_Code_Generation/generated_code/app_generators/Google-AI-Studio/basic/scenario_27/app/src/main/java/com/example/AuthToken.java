package com.example;

import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Model representing authentication tokens stored securely on device for offline reuse.
 */
public class AuthToken {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresAt; // Timestamp in milliseconds
    private long issuedAt;  // Timestamp in milliseconds
    private String scope;

    public AuthToken() {
        this.accessToken = "";
        this.refreshToken = "";
        this.tokenType = "Bearer";
        this.expiresAt = 0;
        this.issuedAt = System.currentTimeMillis();
        this.scope = "read write profile";
    }

    public AuthToken(String accessToken, String refreshToken, long expiresInSeconds) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = "Bearer";
        this.issuedAt = System.currentTimeMillis();
        this.expiresAt = this.issuedAt + (expiresInSeconds * 1000);
        this.scope = "read write profile";
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }

    public long getExpiresAt() { return expiresAt; }
    public void setExpiresAt(long expiresAt) { this.expiresAt = expiresAt; }

    public long getIssuedAt() { return issuedAt; }
    public void setIssuedAt(long issuedAt) { this.issuedAt = issuedAt; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    /**
     * Checks if token is currently valid or expired.
     */
    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAt;
    }

    /**
     * Returns true if token is usable for offline access.
     */
    public boolean isValidForOffline() {
        return !accessToken.isEmpty() && !isExpired();
    }

    /**
     * Formats expiry date for display.
     */
    public String getFormattedExpiration() {
        if (expiresAt == 0) return "Never";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date(expiresAt));
    }

    /**
     * Converts AuthToken object to JSON string.
     */
    public String toJson() {
        try {
            JSONObject json = new JSONObject();
            json.put("accessToken", accessToken);
            json.put("refreshToken", refreshToken);
            json.put("tokenType", tokenType);
            json.put("expiresAt", expiresAt);
            json.put("issuedAt", issuedAt);
            json.put("scope", scope);
            return json.toString();
        } catch (JSONException e) {
            e.printStackTrace();
            return "";
        }
    }

    /**
     * Constructs AuthToken object from JSON string.
     */
    public static AuthToken jsonToToken(String jsonString) {
        if (jsonString == null || jsonString.isEmpty()) {
            return null;
        }
        try {
            JSONObject json = new JSONObject(jsonString);
            AuthToken token = new AuthToken();
            token.setAccessToken(json.optString("accessToken", ""));
            token.setRefreshToken(json.optString("refreshToken", ""));
            token.setTokenType(json.optString("tokenType", "Bearer"));
            token.setExpiresAt(json.optLong("expiresAt", 0));
            token.setIssuedAt(json.optLong("issuedAt", System.currentTimeMillis()));
            token.setScope(json.optString("scope", "read write profile"));
            return token;
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }
}

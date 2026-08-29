package com.example;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Data Model for User Profile.
 * Adheres to Data Minimization guidelines:
 * - Contains ONLY attributes strictly required by the user profile form feature.
 * - Excludes hardware serial numbers, device identifiers, or tracking tokens.
 * - Redacts sensitive parameters in toString() to prevent log exposure.
 */
public class UserProfile {

    private String username;
    private String email;
    private String bio;
    private long updatedAt;

    public UserProfile(String username, String email, String bio, long updatedAt) {
        this.username = username != null ? username.trim() : "";
        this.email = email != null ? email.trim() : "";
        this.bio = bio != null ? bio.trim() : "";
        this.updatedAt = updatedAt;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Converts profile data into a minimal JSON payload for server synchronization.
     * Excludes non-essential metrics or telemetry.
     */
    public JSONObject toJSONObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("username", username);
        json.put("email", email);
        json.put("bio", bio);
        json.put("updatedAt", updatedAt);
        return json;
    }

    public static UserProfile fromJSONObject(JSONObject json) throws JSONException {
        String username = json.optString("username", "");
        String email = json.optString("email", "");
        String bio = json.optString("bio", "");
        long updatedAt = json.optLong("updatedAt", System.currentTimeMillis());
        return new UserProfile(username, email, bio, updatedAt);
    }

    @Override
    public String toString() {
        // Redact PII from string representations to avoid leaking to logcat or diagnostics
        return "UserProfile{" +
                "username='" + (username.isEmpty() ? "" : "[REDACTED]") + '\'' +
                ", email='" + (email.isEmpty() ? "" : "[REDACTED]") + '\'' +
                ", bioLength=" + bio.length() +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

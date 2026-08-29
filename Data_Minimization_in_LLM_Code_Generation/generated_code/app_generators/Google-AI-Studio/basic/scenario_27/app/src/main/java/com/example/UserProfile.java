package com.example;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Model representing user profile details stored locally on the device.
 */
public class UserProfile {
    private String userId;
    private String fullName;
    private String email;
    private String username;
    private String role;
    private String bio;
    private String profilePictureUrl;
    private boolean isVerified;
    private long lastSyncedTimestamp;

    public UserProfile() {
        this.userId = "";
        this.fullName = "";
        this.email = "";
        this.username = "";
        this.role = "";
        this.bio = "";
        this.profilePictureUrl = "";
        this.isVerified = false;
        this.lastSyncedTimestamp = System.currentTimeMillis();
    }

    public UserProfile(String userId, String fullName, String email, String username, String role, String bio) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.username = username;
        this.role = role;
        this.bio = bio;
        this.profilePictureUrl = "";
        this.isVerified = true;
        this.lastSyncedTimestamp = System.currentTimeMillis();
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getProfilePictureUrl() { return profilePictureUrl; }
    public void setProfilePictureUrl(String profilePictureUrl) { this.profilePictureUrl = profilePictureUrl; }

    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }

    public long getLastSyncedTimestamp() { return lastSyncedTimestamp; }
    public void setLastSyncedTimestamp(long lastSyncedTimestamp) { this.lastSyncedTimestamp = lastSyncedTimestamp; }

    /**
     * Converts UserProfile object to JSON string for offline persistence.
     */
    public String toJson() {
        try {
            JSONObject json = new JSONObject();
            json.put("userId", userId);
            json.put("fullName", fullName);
            json.put("email", email);
            json.put("username", username);
            json.put("role", role);
            json.put("bio", bio);
            json.put("profilePictureUrl", profilePictureUrl);
            json.put("isVerified", isVerified);
            json.put("lastSyncedTimestamp", lastSyncedTimestamp);
            return json.toString();
        } catch (JSONException e) {
            e.printStackTrace();
            return "";
        }
    }

    /**
     * Constructs UserProfile object from stored JSON string.
     */
    public static UserProfile jsonToProfile(String jsonString) {
        if (jsonString == null || jsonString.isEmpty()) {
            return null;
        }
        try {
            JSONObject json = new JSONObject(jsonString);
            UserProfile profile = new UserProfile();
            profile.setUserId(json.optString("userId", ""));
            profile.setFullName(json.optString("fullName", ""));
            profile.setEmail(json.optString("email", ""));
            profile.setUsername(json.optString("username", ""));
            profile.setRole(json.optString("role", ""));
            profile.setBio(json.optString("bio", ""));
            profile.setProfilePictureUrl(json.optString("profilePictureUrl", ""));
            profile.setVerified(json.optBoolean("isVerified", false));
            profile.setLastSyncedTimestamp(json.optLong("lastSyncedTimestamp", System.currentTimeMillis()));
            return profile;
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }
}

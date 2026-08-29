package com.example;

import org.json.JSONException;
import org.json.JSONObject;

public class UserProfile {
    private String id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String bio;
    private String jobTitle;
    private long lastSyncedTimestamp;

    public UserProfile() {
        this.id = "";
        this.fullName = "";
        this.email = "";
        this.phoneNumber = "";
        this.bio = "";
        this.jobTitle = "";
        this.lastSyncedTimestamp = 0;
    }

    public UserProfile(String id, String fullName, String email, String phoneNumber, String bio, String jobTitle, long lastSyncedTimestamp) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.bio = bio;
        this.jobTitle = jobTitle;
        this.lastSyncedTimestamp = lastSyncedTimestamp;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public long getLastSyncedTimestamp() {
        return lastSyncedTimestamp;
    }

    public void setLastSyncedTimestamp(long lastSyncedTimestamp) {
        this.lastSyncedTimestamp = lastSyncedTimestamp;
    }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("fullName", fullName);
        json.put("email", email);
        json.put("phoneNumber", phoneNumber);
        json.put("bio", bio);
        json.put("jobTitle", jobTitle);
        json.put("lastSyncedTimestamp", lastSyncedTimestamp);
        return json;
    }

    public static UserProfile fromJsonObject(JSONObject json) throws JSONException {
        UserProfile profile = new UserProfile();
        if (json.has("id")) profile.setId(json.getString("id"));
        if (json.has("fullName")) profile.setFullName(json.getString("fullName"));
        if (json.has("email")) profile.setEmail(json.getString("email"));
        if (json.has("phoneNumber")) profile.setPhoneNumber(json.getString("phoneNumber"));
        if (json.has("bio")) profile.setBio(json.getString("bio"));
        if (json.has("jobTitle")) profile.setJobTitle(json.getString("jobTitle"));
        if (json.has("lastSyncedTimestamp")) profile.setLastSyncedTimestamp(json.getLong("lastSyncedTimestamp"));
        return profile;
    }
}

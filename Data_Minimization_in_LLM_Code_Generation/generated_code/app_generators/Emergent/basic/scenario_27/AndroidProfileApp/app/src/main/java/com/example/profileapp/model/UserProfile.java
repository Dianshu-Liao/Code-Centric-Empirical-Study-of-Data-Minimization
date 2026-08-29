package com.example.profileapp.model;

import java.io.Serializable;

/**
 * Immutable-ish representation of a user's profile details that are persisted
 * on the device for offline reuse.
 */
public class UserProfile implements Serializable {

    private String userId;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String avatarUrl;

    public UserProfile() {
        // Required for Gson deserialization.
    }

    public UserProfile(String userId, String username, String fullName,
                       String email, String phone, String avatarUrl) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}

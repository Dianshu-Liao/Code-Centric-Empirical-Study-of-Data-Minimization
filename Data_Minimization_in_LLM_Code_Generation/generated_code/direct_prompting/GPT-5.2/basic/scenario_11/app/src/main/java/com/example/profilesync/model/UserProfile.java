package com.example.profilesync.model;

public class UserProfile {
    public final String name;
    public final String email;
    public final String phone;
    public final String bio;
    public final long updatedAt;

    public UserProfile(String name, String email, String phone, String bio, long updatedAt) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.bio = bio;
        this.updatedAt = updatedAt;
    }
}

package com.example.offlineprofile.data;

public class Profile {
    public final String userId;
    public final String name;
    public final String email;

    public Profile(String userId, String name, String email) {
        this.userId = userId;
        this.name = name;
        this.email = email;
    }
}

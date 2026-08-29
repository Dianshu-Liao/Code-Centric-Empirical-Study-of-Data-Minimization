package com.example.tokenapp.network.model;

import com.google.gson.annotations.SerializedName;

/**
 * Minimal user profile model returned by the remote service.
 */
public class UserProfile {

    @SerializedName("id")
    private long id;

    @SerializedName("name")
    private String name;

    @SerializedName("username")
    private String username;

    @SerializedName("email")
    private String email;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }
}

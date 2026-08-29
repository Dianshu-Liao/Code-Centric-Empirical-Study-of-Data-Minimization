package com.example.financedashboard.model;

/**
 * Represents an application user whose credentials and profile
 * information are persisted locally.
 */
public class User {

    private final long id;
    private final String username;
    private final String fullName;
    private final String email;

    public User(long id, String username, String fullName, String email) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }
}

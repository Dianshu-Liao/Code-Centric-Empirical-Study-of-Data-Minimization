package com.example.authapp;

public class AuthResult {
    private final String userEmail;

    public AuthResult(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserEmail() {
        return userEmail;
    }
}

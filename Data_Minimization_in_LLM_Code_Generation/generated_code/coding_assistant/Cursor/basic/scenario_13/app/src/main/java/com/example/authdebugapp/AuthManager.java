package com.example.authdebugapp;

import android.text.TextUtils;
import android.util.Patterns;

public final class AuthManager {

    private static final String DEMO_EMAIL = "user@example.com";
    private static final String DEMO_PASSWORD = "Password123";

    private AuthManager() {
    }

    public enum AuthResult {
        SUCCESS,
        EMPTY_FIELDS,
        INVALID_EMAIL_FORMAT,
        WEAK_PASSWORD,
        WRONG_CREDENTIALS
    }

    public static AuthResult authenticate(String email, String password) {
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            return AuthResult.EMPTY_FIELDS;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return AuthResult.INVALID_EMAIL_FORMAT;
        }

        if (password.length() < 8) {
            return AuthResult.WEAK_PASSWORD;
        }

        boolean isEmailMatch = DEMO_EMAIL.equalsIgnoreCase(email.trim());
        boolean isPasswordMatch = DEMO_PASSWORD.equals(password);
        return (isEmailMatch && isPasswordMatch) ? AuthResult.SUCCESS : AuthResult.WRONG_CREDENTIALS;
    }
}

package com.example.authapp;

import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;

import java.util.Locale;

public class AuthManager {

    public interface AuthCallback {
        void onSuccess(AuthResult result);
        void onFailure(AuthError error);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Demo credentials (replace with real backend/Firebase as needed)
    private static final String DEMO_EMAIL = "user@example.com";
    private static final String DEMO_PASSWORD = "password123";

    public void login(String email, String password, AuthCallback callback) {
        // Simulate network delay
        mainHandler.postDelayed(() -> {
            AuthError error = validate(email, password);
            if (error == null) {
                callback.onSuccess(new AuthResult(email));
            } else {
                callback.onFailure(error);
            }
        }, 700);
    }

    private AuthError validate(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            return new AuthError(AuthError.Code.EMPTY_EMAIL,
                    "Email is empty",
                    "Please enter your email.",
                    null);
        }

        if (!isValidEmail(email)) {
            return new AuthError(AuthError.Code.INVALID_EMAIL_FORMAT,
                    "Email format invalid: " + email,
                    "Email format is invalid.",
                    null);
        }

        if (password == null || password.isEmpty()) {
            return new AuthError(AuthError.Code.EMPTY_PASSWORD,
                    "Password is empty",
                    "Please enter your password.",
                    null);
        }

        if (password.length() < 6) {
            return new AuthError(AuthError.Code.WEAK_PASSWORD,
                    "Password too short (len=" + password.length() + ")",
                    "Password is too short.",
                    null);
        }

        // Case-insensitive email match for demo
        boolean emailOk = DEMO_EMAIL.toLowerCase(Locale.US).equals(email.toLowerCase(Locale.US));
        boolean passOk = DEMO_PASSWORD.equals(password);

        if (!emailOk) {
            return new AuthError(AuthError.Code.USER_NOT_FOUND,
                    "No user for email=" + email,
                    "No account found for that email.",
                    null);
        }

        if (!passOk) {
            return new AuthError(AuthError.Code.WRONG_PASSWORD,
                    "Wrong password for email=" + email,
                    "Incorrect password.",
                    null);
        }

        return null;
    }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
}

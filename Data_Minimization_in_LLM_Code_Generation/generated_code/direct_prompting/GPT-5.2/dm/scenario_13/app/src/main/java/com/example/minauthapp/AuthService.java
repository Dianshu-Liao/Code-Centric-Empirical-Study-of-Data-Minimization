package com.example.minauthapp;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Lightweight local authentication stub.
 * Data minimization: no network, no storage, no tokens, no identifiers.
 */
public final class AuthService {

    // Demo-only fixed credentials (not user-provided storage).
    // In real apps, never hardcode credentials; use a backend and short-lived tokens.
    private static final String DEMO_EMAIL = "user@example.com";
    private static final String DEMO_PASSWORD = "password123";

    @NonNull
    public AuthResult signIn(@NonNull String email, @NonNull String password) {
        String normalizedEmail = email.trim().toLowerCase(Locale.US);

        if (!isPlausibleEmail(normalizedEmail)) {
            return AuthResult.failure(AuthFailureReason.INVALID_EMAIL_FORMAT);
        }
        if (password.length() < 6) {
            return AuthResult.failure(AuthFailureReason.WEAK_PASSWORD);
        }

        if (DEMO_EMAIL.equals(normalizedEmail) && DEMO_PASSWORD.equals(password)) {
            return AuthResult.success();
        }

        return AuthResult.failure(AuthFailureReason.INVALID_CREDENTIALS);
    }

    private boolean isPlausibleEmail(@NonNull String email) {
        int at = email.indexOf('@');
        if (at <= 0) return false;
        int dot = email.lastIndexOf('.');
        return dot > at + 1 && dot < email.length() - 1;
    }
}

package com.example;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Patterns;

/**
 * Authentication Repository handling email-password authentication logic with
 * privacy-preserving error handling and non-PII debugging output.
 */
public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(String sessionToken);
        void onFailure(String errorCode, String userFriendlyMessage);
    }

    // Standard Non-PII Error Codes
    public static final String ERR_EMPTY_EMAIL = "AUTH_ERR_01_EMPTY_EMAIL";
    public static final String ERR_INVALID_EMAIL_FORMAT = "AUTH_ERR_02_INVALID_EMAIL_FORMAT";
    public static final String ERR_EMPTY_PASSWORD = "AUTH_ERR_03_EMPTY_PASSWORD";
    public static final String ERR_PASSWORD_TOO_SHORT = "AUTH_ERR_04_PASSWORD_SHORT";
    public static final String ERR_INVALID_CREDENTIALS = "AUTH_ERR_05_INVALID_CREDENTIALS";
    public static final String ERR_ACCOUNT_LOCKED = "AUTH_ERR_06_ACCOUNT_LOCKED";

    private int failedAttempts = 0;
    private static final int MAX_FAILED_ATTEMPTS = 5;

    public void login(final String email, final String password, final AuthCallback callback) {
        AuthLogger.logDebug("Login request initiated");

        // Validate Input locally before processing
        if (TextUtils.isEmpty(email)) {
            AuthLogger.logAuthFailure(ERR_EMPTY_EMAIL, "Email field was left blank");
            callback.onFailure(ERR_EMPTY_EMAIL, "Please enter your email address.");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            AuthLogger.logAuthFailure(ERR_INVALID_EMAIL_FORMAT, "Email failed regex validation");
            callback.onFailure(ERR_INVALID_EMAIL_FORMAT, "Please enter a valid email address.");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            AuthLogger.logAuthFailure(ERR_EMPTY_PASSWORD, "Password field was left blank");
            callback.onFailure(ERR_EMPTY_PASSWORD, "Please enter your password.");
            return;
        }

        if (password.length() < 6) {
            AuthLogger.logAuthFailure(ERR_PASSWORD_TOO_SHORT, "Password below minimum length requirement");
            callback.onFailure(ERR_PASSWORD_TOO_SHORT, "Password must be at least 6 characters.");
            return;
        }

        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            AuthLogger.logAuthFailure(ERR_ACCOUNT_LOCKED, "Max failed login attempts exceeded");
            callback.onFailure(ERR_ACCOUNT_LOCKED, "Too many failed attempts. Account temporarily locked.");
            return;
        }

        // Simulate asynchronous authentication processing
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // For demo verification purposes, check dummy credentials
                // In production, send short-lived scoped request without logging payload PII
                if ("user@example.com".equalsIgnoreCase(email.trim()) && "password123".equals(password)) {
                    failedAttempts = 0;
                    AuthLogger.logDebug("Authentication succeeded");
                    // Issue short-lived, task-specific token (Guideline compliant)
                    String shortLivedToken = "token_" + System.currentTimeMillis();
                    callback.onSuccess(shortLivedToken);
                } else {
                    failedAttempts++;
                    AuthLogger.logAuthFailure(ERR_INVALID_CREDENTIALS,
                            "Failed attempt " + failedAttempts + " of " + MAX_FAILED_ATTEMPTS);
                    callback.onFailure(ERR_INVALID_CREDENTIALS, "Invalid email or password.");
                }
            }
        }, 800);
    }
}

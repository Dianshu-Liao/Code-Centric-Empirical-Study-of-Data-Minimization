package com.securelogin.app;

import android.content.Context;
import android.util.Log;

/**
 * Handles email-password authentication with debug logging for failures.
 *
 * Logging policy:
 *   - All log statements are guarded by BuildConfig.DEBUG_LOG (false in release).
 *   - Raw credentials (passwords) are NEVER logged — only sanitized failure reasons.
 *   - User email is redacted in logs: only domain shown (e.g. "***@example.com").
 *   - ProGuard strips all Log.d/v/i calls in release builds.
 */
public class AuthManager {

    private static final String TAG = "AuthManager";

    // Simulated credential store (in production, this would be a remote server)
    // Hardcoded ONLY for demo — production uses server-side verification
    private static final String DEMO_EMAIL = "user@example.com";
    private static final String DEMO_PASSWORD_HASH = hashForDemo("password123");

    private final SessionManager sessionManager;
    private final DatabaseHelper databaseHelper;

    public AuthManager(Context context) {
        this.sessionManager = new SessionManager(context);
        this.databaseHelper = new DatabaseHelper(context);
    }

    /**
     * Result wrapper for login outcomes.
     */
    public static class LoginResult {
        public final boolean success;
        public final String errorCode;
        public final String displayName;

        private LoginResult(boolean success, String errorCode, String displayName) {
            this.success = success;
            this.errorCode = errorCode;
            this.displayName = displayName;
        }

        public static LoginResult success(String displayName) {
            return new LoginResult(true, null, displayName);
        }

        public static LoginResult failure(String errorCode) {
            return new LoginResult(false, errorCode, null);
        }
    }

    /**
     * Attempts email-password login. On failure, logs diagnostic info (no credentials).
     */
    public LoginResult login(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            logFailure("LOGIN_EMPTY_EMAIL", "Login attempt with empty email");
            return LoginResult.failure("EMAIL_REQUIRED");
        }

        if (password == null || password.isEmpty()) {
            logFailure("LOGIN_EMPTY_PASSWORD",
                    "Login attempt with empty password for " + redactEmail(email));
            return LoginResult.failure("PASSWORD_REQUIRED");
        }

        // Validate email format
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            logFailure("LOGIN_INVALID_EMAIL_FORMAT",
                    "Login attempt with malformed email: " + redactEmail(email));
            return LoginResult.failure("INVALID_EMAIL");
        }

        // Simulated credential check
        if (!DEMO_EMAIL.equalsIgnoreCase(email)) {
            logFailure("LOGIN_UNKNOWN_EMAIL",
                    "Login attempt for unknown email: " + redactEmail(email));
            return LoginResult.failure("INVALID_CREDENTIALS");
        }

        String inputHash = hashForDemo(password);
        if (!DEMO_PASSWORD_HASH.equals(inputHash)) {
            logFailure("LOGIN_WRONG_PASSWORD",
                    "Login attempt with incorrect password for " + redactEmail(email));
            return LoginResult.failure("INVALID_CREDENTIALS");
        }

        // Success — create session and persist profile metadata
        String displayName = deriveDisplayName(email);
        sessionManager.createSession(email, displayName);
        databaseHelper.upsertProfile(email, displayName);

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Login successful for " + redactEmail(email));
        }

        return LoginResult.success(displayName);
    }

    /**
     * Determines whether a valid session exists.
     */
    public boolean isLoggedIn() {
        return sessionManager.isSessionValid();
    }

    /**
     * Performs logout: destroys session, purges expired records.
     */
    public void logout() {
        String email = sessionManager.getUserEmail();
        sessionManager.destroySession();
        databaseHelper.purgeExpiredRecords();

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "User logged out: " + redactEmail(email));
        }
    }

    /**
     * Returns the current user's display name.
     */
    public String getDisplayName() {
        return sessionManager.getUserDisplayName();
    }

    // ---- Private helpers ----

    /**
     * Logs an authentication failure event. NEVER includes raw credentials.
     * Guarded by BuildConfig.DEBUG_LOG — stripped entirely in release builds.
     */
    private void logFailure(String errorCode, String sanitizedMessage) {
        if (BuildConfig.DEBUG_LOG) {
            Log.w(TAG, "[" + errorCode + "] " + sanitizedMessage);
        }
    }

    /**
     * Redacts an email address for logging: shows only the domain.
     * "john.doe@gmail.com" → "j***@gmail.com"
     */
    private String redactEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int atIndex = email.indexOf('@');
        String localPart = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        String redactedLocal = localPart.length() <= 1
                ? localPart
                : localPart.charAt(0) + "***";
        return redactedLocal + domain;
    }

    /**
     * Derives a display name from the email local part.
     */
    private String deriveDisplayName(String email) {
        if (email == null || !email.contains("@")) return "User";
        String local = email.substring(0, email.indexOf('@'));
        // Capitalize first letter
        if (local.isEmpty()) return "User";
        return Character.toUpperCase(local.charAt(0)) + local.substring(1);
    }

    /**
     * Demo-only hash. Production MUST use server-side verification with proper
     * password hashing (bcrypt/argon2). This is NOT cryptographically secure.
     */
    private static String hashForDemo(String input) {
        // Simple demo hash — NOT for production use
        long h = 1125899906842597L;
        for (int i = 0; i < input.length(); i++) {
            h = 31 * h + input.charAt(i);
        }
        return Long.toHexString(h);
    }
}

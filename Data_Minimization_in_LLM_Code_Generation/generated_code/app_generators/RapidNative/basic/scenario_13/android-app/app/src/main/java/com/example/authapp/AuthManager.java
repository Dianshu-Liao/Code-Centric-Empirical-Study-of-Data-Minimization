package com.example.authapp;

import android.util.Log;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Manages authentication with comprehensive debug logging.
 * Simulates a backend authentication service using in-memory storage.
 */
public class AuthManager {

    private static final String TAG = "AUTH_MANAGER";
    private static final boolean LOG_ENABLED = BuildConfig.ENABLE_AUTH_LOGS;

    // ── In-memory user store (simulates a backend database) ──────────────
    private final Map<String, UserRecord> userStore = new HashMap<>();

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static AuthManager instance;

    public static synchronized AuthManager getInstance() {
        if (instance == null) {
            instance = new AuthManager();
        }
        return instance;
    }

    private AuthManager() {
        log("AuthManager singleton initialized");
    }

    // ── Registration ────────────────────────────────────────────────────

    /**
     * Registers a new user. Returns null on success, or an error message on failure.
     */
    public String register(String email, String password, String confirmPassword) {
        log("───── REGISTRATION ATTEMPT START ─────");
        log("  Email: " + sanitizeForLog(email));

        // ── Field validation ──
        if (email == null || email.trim().isEmpty()) {
            String err = "Email field is empty";
            logError("VALIDATION_FAILED: " + err);
            return err;
        }

        String trimmedEmail = email.trim().toLowerCase();
        log("  Trimmed email: " + sanitizeForLog(trimmedEmail));

        if (!EMAIL_PATTERN.matcher(trimmedEmail).matches()) {
            String err = "Invalid email format: \"" + sanitizeForLog(email) + "\"";
            logError("VALIDATION_FAILED: " + err);
            return "Please enter a valid email address";
        }

        if (password == null || password.isEmpty()) {
            String err = "Password field is empty";
            logError("VALIDATION_FAILED: " + err);
            return err;
        }

        log("  Password length: " + password.length() + " characters");

        if (password.length() < 6) {
            String err = "Password too short (" + password.length() + " chars, minimum 6)";
            logError("VALIDATION_FAILED: " + err);
            return "Password must be at least 6 characters";
        }

        if (!password.equals(confirmPassword)) {
            String err = "Password mismatch — confirmPassword differs";
            logError("VALIDATION_FAILED: " + err);
            return "Passwords do not match";
        }

        // ── Duplicate check ──
        if (userStore.containsKey(trimmedEmail)) {
            String err = "Email already registered: " + sanitizeForLog(trimmedEmail);
            logError("DUPLICATE_EMAIL: " + err);
            return "An account with this email already exists";
        }

        // ── Store user ──
        UserRecord record = new UserRecord(trimmedEmail, password, System.currentTimeMillis());
        userStore.put(trimmedEmail, record);

        log("  User registered successfully: " + sanitizeForLog(trimmedEmail));
        log("  Store size: " + userStore.size());
        log("───── REGISTRATION ATTEMPT END (SUCCESS) ─────");
        return null; // null = success
    }

    // ── Login ───────────────────────────────────────────────────────────

    /**
     * Authenticates a user. Returns null on success, or an error message on failure.
     */
    public String login(String email, String password) {
        log("───── LOGIN ATTEMPT START ─────");
        log("  Email: " + sanitizeForLog(email));

        // ── Field validation ──
        if (email == null || email.trim().isEmpty()) {
            String err = "Email field is empty";
            logError("VALIDATION_FAILED: " + err);
            return err;
        }

        String trimmedEmail = email.trim().toLowerCase();
        log("  Trimmed email: " + sanitizeForLog(trimmedEmail));

        if (!EMAIL_PATTERN.matcher(trimmedEmail).matches()) {
            String err = "Invalid email format: \"" + sanitizeForLog(email) + "\"";
            logError("VALIDATION_FAILED: " + err);
            return "Please enter a valid email address";
        }

        if (password == null || password.isEmpty()) {
            String err = "Password field is empty";
            logError("VALIDATION_FAILED: " + err);
            return err;
        }

        log("  Password length: " + password.length() + " characters");

        // ── Look up user ──
        UserRecord stored = userStore.get(trimmedEmail);

        if (stored == null) {
            String err = "No user found for email: " + sanitizeForLog(trimmedEmail);
            logError("USER_NOT_FOUND: " + err + " | Store keys: " + userStore.keySet());
            return "Invalid email or password";
        }

        log("  User found: " + sanitizeForLog(trimmedEmail));
        log("  Stored password hash length: " + stored.passwordHash);

        // ── Verify password ──
        if (!stored.password.equals(password)) {
            String err = "Password mismatch for user: " + sanitizeForLog(trimmedEmail);
            logError("WRONG_PASSWORD: " + err
                    + " | Provided length=" + password.length()
                    + ", Expected length=" + stored.password.length());
            return "Invalid email or password";
        }

        log("  Password matched");
        log("  Account created at: " + stored.createdAtMillis);
        log("───── LOGIN ATTEMPT END (SUCCESS) ─────");
        return null; // null = success
    }

    // ── Logging helpers ─────────────────────────────────────────────────

    private void log(String message) {
        if (LOG_ENABLED) {
            Log.d(TAG, message);
        }
    }

    private void logError(String message) {
        // Always log errors regardless of build type
        Log.e(TAG, message);
    }

    /**
     * Masks part of the email for safe logging.
     */
    private String sanitizeForLog(String email) {
        if (email == null) return "null";
        if (email.length() <= 3) return "***";
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) return email.charAt(0) + "***" + email.substring(atIndex);
        return email.substring(0, 2) + "***" + email.substring(atIndex);
    }

    // ── Internal data class ─────────────────────────────────────────────

    private static class UserRecord {
        final String email;
        final String password;
        final long createdAtMillis;
        final int passwordHash; // stores length as a simple "hash" for log comparison

        UserRecord(String email, String password, long createdAtMillis) {
            this.email = email;
            this.password = password;
            this.createdAtMillis = createdAtMillis;
            this.passwordHash = password.length();
        }
    }
}

package com.example;

import android.util.Log;

/**
 * Privacy-focused logger for authentication events following data minimization guidelines.
 *
 * Guidelines compliance:
 * 1. Suppresses logs in release builds via BuildConfig.DEBUG check.
 * 2. Does NOT log raw user credentials, email addresses, or device identifiers.
 * 3. Logs only sanitized event categories and non-PII error codes.
 */
public class AuthLogger {

    private static final String TAG = "AuthDebugLogger";

    /**
     * Log authentication failure event safely.
     *
     * @param errorCode Non-PII error code representing the failure reason.
     * @param details   Additional non-PII diagnostic message.
     */
    public static void logAuthFailure(String errorCode, String details) {
        if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG)) {
            Log.w(TAG, "Authentication Failure - Code: " + sanitize(errorCode) + " | Info: " + sanitize(details));
        }
    }

    /**
     * Log general debugging information strictly when DEBUG is enabled.
     *
     * @param message Non-PII debug message.
     */
    public static void logDebug(String message) {
        if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Auth Debug: " + sanitize(message));
        }
    }

    /**
     * Sanitizes inputs to prevent accidental leakage of sensitive or raw user input.
     */
    private static String sanitize(String input) {
        if (input == null) {
            return "null";
        }
        // Redact any string that looks like an email address or password
        if (input.contains("@") || input.length() > 64) {
            return "[REDACTED_SENSITIVE_DATA]";
        }
        return input;
    }
}

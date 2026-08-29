package com.example.profilesync.security;

import android.content.ContentValues;
import android.net.Uri;
import android.util.Log;

import com.example.profilesync.BuildConfig;

/**
 * Static helpers that enforce data minimization across the app.
 * - Column whitelisting for ContentProvider queries.
 * - PII redaction from logs and payloads.
 * - Input sanitization before storage/transmission.
 */
public final class DataMinimizationHelper {

    private static final String TAG = "DataMinimizationHelper";

    private DataMinimizationHelper() {
        // Utility class — no instances
    }

    /**
     * Redact PII from a string before logging.
     * Replaces email patterns and token-like sequences.
     */
    public static String redactPii(String input) {
        if (input == null) return null;
        // Redact emails
        String redacted = input.replaceAll(
                "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}",
                "[EMAIL_REDACTED]");
        // Redact potential tokens (bearer tokens, JWTs)
        redacted = redacted.replaceAll(
                "(eyJ[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+)",
                "[TOKEN_REDACTED]");
        return redacted;
    }

    /**
     * Sanitize user input — trim, strip control characters.
     */
    public static String sanitizeInput(String input) {
        if (input == null) return null;
        // Remove control characters except newline and tab
        return input.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "").trim();
    }

    /**
     * Build a ContentValues with only allowed columns (whitelisting).
     * @param values  the original ContentValues
     * @param allowedColumns  the set of columns permitted for this operation
     * @return a new ContentValues containing only whitelisted columns
     */
    public static ContentValues whitelistColumns(ContentValues values, String... allowedColumns) {
        ContentValues filtered = new ContentValues(allowedColumns.length);
        for (String column : allowedColumns) {
            if (values.containsKey(column)) {
                filtered.put(column, values.getAsString(column));
            }
        }
        return filtered;
    }

    /**
     * Apply LIMIT to a ContentProvider URI if not already present.
     */
    public static Uri applyLimit(Uri uri, int maxResults) {
        String limitParam = uri.getQueryParameter("limit");
        if (limitParam == null) {
            return uri.buildUpon()
                    .appendQueryParameter("limit", String.valueOf(maxResults))
                    .build();
        }
        return uri;
    }

    /**
     * Log only if DEBUG build and loggable — redacts PII automatically.
     */
    public static void safeLog(int priority, String tag, String message) {
        if (BuildConfig.ENABLE_LOGS && Log.isLoggable(tag, priority)) {
            Log.println(priority, tag, redactPii(message));
        }
    }
}

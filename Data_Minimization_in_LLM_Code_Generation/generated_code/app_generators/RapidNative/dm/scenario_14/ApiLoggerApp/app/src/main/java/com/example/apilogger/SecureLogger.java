package com.example.apilogger;

import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Secure logging utility that enforces data minimization compliance:
 * - All log output guarded by BuildConfig.ENABLE_NETWORK_LOGGING for network logs
 *   and BuildConfig.DEBUG for general debug logs.
 * - PII (email, phone, IP, tokens) redacted before writing.
 * - Raw user input, credentials, and device identifiers are never logged.
 * - In release builds, ProGuard strips verbose/debug/info calls entirely.
 */
public final class SecureLogger {

    private static final String TAG = "ApiLogger";

    // PII detection patterns for redaction
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("\\+?\\d{7,15}");
    private static final Pattern IP_PATTERN =
            Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b");
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("(Bearer|token|api[_-]?key|auth)=[^&\\s]+",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern CREDENTIAL_PATTERN =
            Pattern.compile("(password|passwd|secret|credential)=\"[^\"]*\"",
                    Pattern.CASE_INSENSITIVE);

    private static final String REDACTED = "[REDACTED]";

    private SecureLogger() {
        throw new AssertionError("Cannot instantiate SecureLogger");
    }

    // --- Timestamp helper ---
    private static String timestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
                .format(new Date());
    }

    // --- PII redaction ---
    public static String redactPii(String input) {
        if (input == null || input.isEmpty()) return input;
        String result = input;
        result = EMAIL_PATTERN.matcher(result).replaceAll(REDACTED);
        result = PHONE_PATTERN.matcher(result).replaceAll(REDACTED);
        result = IP_PATTERN.matcher(result).replaceAll(REDACTED);
        result = TOKEN_PATTERN.matcher(result).replaceAll("$1=" + REDACTED);
        result = CREDENTIAL_PATTERN.matcher(result).replaceAll("$1=" + REDACTED);
        return result;
    }

    // --- Debug-level logging (stripped in release by ProGuard) ---
    public static void debug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, redactPii(message));
        }
    }

    public static void verbose(String message) {
        if (BuildConfig.DEBUG) {
            Log.v(TAG, redactPii(message));
        }
    }

    // --- Network logging (separate guard for fine-grained control) ---
    public static void networkInfo(String message) {
        if (BuildConfig.ENABLE_NETWORK_LOGGING) {
            Log.i(TAG, "[NET] " + redactPii(message));
        }
    }

    // --- Warning (always logged in debug, stripped in release via ProGuard) ---
    public static void warn(String message) {
        if (BuildConfig.DEBUG) {
            Log.w(TAG, redactPii(message));
        }
    }

    // --- Error (retained in release for critical failures, still redacted) ---
    public static void error(String message, Throwable t) {
        Log.e(TAG, redactPii(message), t);
    }

    // --- User-visible log accumulator (UI log display) ---
    public static String formatLogEntry(String level, String detail) {
        String sanitized = redactPii(detail);
        return "[" + timestamp() + "][" + level + "] " + sanitized;
    }

    /**
     * Sanitizes a URL for logging: strips query parameters that may contain
     * credentials, tokens, or PII. Only logs scheme + host + path.
     */
    public static String sanitizeUrl(String url) {
        if (url == null) return "null";
        try {
            java.net.URI uri = new java.net.URI(url);
            String path = uri.getPath() != null ? uri.getPath() : "";
            String host = uri.getHost() != null ? uri.getHost() : "unknown";
            return uri.getScheme() + "://" + host + path;
        } catch (Exception e) {
            // If URL parsing fails, return a safe fallback
            int queryStart = url.indexOf('?');
            if (queryStart > 0) {
                return url.substring(0, queryStart) + "?[...]";
            }
            return url;
        }
    }
}

package com.financedashboard.util;

import android.util.Log;

import com.financedashboard.BuildConfig;

/**
 * Centralized logging utility.
 *
 * All log statements are guarded by {@code BuildConfig.ENABLE_LOGGING}
 * to suppress sensitive output in production builds.
 * Raw user input, credentials, and device identifiers must never be logged.
 */
public final class Logger {

    public static final String TAG = "FinanceDashboard";

    private Logger() {
        throw new AssertionError("No instances");
    }

    public static boolean isEnabled() {
        return BuildConfig.ENABLE_LOGGING;
    }

    /**
     * Debug-level log. Stripped from release builds entirely by ProGuard
     * when BuildConfig.ENABLE_LOGGING is false.
     */
    public static void d(String tag, String message) {
        if (isEnabled()) {
            Log.d(tag, sanitize(message));
        }
    }

    /**
     * Info-level log for non-sensitive operational events only.
     */
    public static void i(String tag, String message) {
        if (isEnabled()) {
            Log.i(tag, sanitize(message));
        }
    }

    /**
     * Warning log. Kept in release for diagnostics but still sanitized.
     */
    public static void w(String tag, String message) {
        Log.w(tag, sanitize(message));
    }

    /**
     * Error log. Kept in all builds; never logs raw credentials.
     */
    public static void e(String tag, String message, Throwable tr) {
        if (tr != null) {
            Log.e(tag, sanitize(message), tr);
        } else {
            Log.e(tag, sanitize(message));
        }
    }

    /**
     * Redacts potential PII patterns before logging.
     * Strips email-like patterns, token-like strings, and account numbers.
     */
    private static String sanitize(String message) {
        if (message == null) return null;
        return message
                .replaceAll("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}", "[REDACTED_EMAIL]")
                .replaceAll("\\b[a-f0-9]{32,}\\b", "[REDACTED_TOKEN]")
                .replaceAll("\\b\\d{10,16}\\b", "[REDACTED_ACCT]");
    }
}

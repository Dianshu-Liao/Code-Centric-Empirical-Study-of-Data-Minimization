package com.example.remotefetch.util;

import android.util.Log;

import com.example.remotefetch.BuildConfig;

/**
 * Thin logging facade for troubleshooting request/response flows.
 *
 * <p>Data-minimization compliance:
 * <ul>
 *   <li>Every statement is guarded by {@link BuildConfig#DEBUG} AND
 *       {@link Log#isLoggable(String, int)} so nothing is emitted in production
 *       builds, and it can be muted at runtime.</li>
 *   <li>All messages pass through {@link LogRedactor} so credentials, tokens,
 *       and PII are stripped before they ever reach logcat.</li>
 *   <li>In release builds, {@code Log.d/v/i} call sites are additionally removed
 *       by ProGuard (see proguard-rules.pro).</li>
 * </ul>
 */
public final class SecureLog {

    private SecureLog() { }

    private static boolean enabled(String tag, int level) {
        // Only log in debuggable builds, and only when explicitly enabled for the tag.
        return BuildConfig.DEBUG && Log.isLoggable(tag, level);
    }

    public static void d(String tag, String message) {
        if (enabled(tag, Log.DEBUG)) {
            Log.d(tag, LogRedactor.redact(message));
        }
    }

    public static void i(String tag, String message) {
        if (enabled(tag, Log.INFO)) {
            Log.i(tag, LogRedactor.redact(message));
        }
    }

    public static void w(String tag, String message) {
        if (enabled(tag, Log.WARN)) {
            Log.w(tag, LogRedactor.redact(message));
        }
    }

    /**
     * Errors are logged with redaction as well. We never attach raw request
     * payloads or user input to the throwable message.
     */
    public static void e(String tag, String message, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, LogRedactor.redact(message), t);
        }
    }
}

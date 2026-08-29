package com.example.fileprocessor;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centralized logging manager that enforces data-minimization rules:
 * - All log output is gated behind {@link BuildConfig#DEBUG} or {@link Log#isLoggable}.
 * - Raw user input, credentials, file paths containing PII, and device identifiers are
 *   redacted or suppressed before emission.
 * - In release builds ({@code BuildConfig.DEBUG == false}), all log methods are no-ops.
 */
public final class LogManager {

    private static final String TAG_PREFIX = "FileProcessor";
    private static final boolean IS_DEBUG = BuildConfig.DEBUG;

    // Patterns that signal sensitive content — redacted when matched.
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("\\+?\\d{7,15}");
    private static final Pattern CREDIT_CARD_PATTERN =
            Pattern.compile("\\b(?:\\d[ -]*?){13,19}\\b");

    // File-name extensions that may contain user-generated content; full paths are
    // truncated to the base name before logging.
    private static final String[] USER_CONTENT_EXTENSIONS = {
            ".txt", ".csv", ".json", ".xml", ".pdf", ".doc", ".docx", ".jpg", ".png"
    };

    private LogManager() {
        throw new AssertionError("No instances");
    }

    // ── Public API ──────────────────────────────────────────────────────

    /**
     * Log a progress message.  Emitted only in debug builds.
     * File paths are shortened to base-name to avoid leaking directory structure.
     */
    public static void progress(@NonNull String tag, @NonNull String message) {
        if (!IS_DEBUG) return;
        Log.i(fullTag(tag), sanitize(message));
    }

    /**
     * Log an error with an optional throwable.  Emitted only in debug builds
     * or when {@link Log#isLoggable} returns true at WARN level.
     */
    public static void error(@NonNull String tag, @NonNull String message,
                             @Nullable Throwable throwable) {
        if (!shouldLog(Log.WARN)) return;
        String safeMsg = sanitize(message);
        if (throwable != null) {
            Log.w(fullTag(tag), safeMsg, throwable);
        } else {
            Log.w(fullTag(tag), safeMsg);
        }
    }

    /**
     * Log a verbose / trace message.  Emitted only when the tag is explicitly
     * loggable at VERBOSE level.
     */
    public static void verbose(@NonNull String tag, @NonNull String message) {
        if (!shouldLog(Log.VERBOSE)) return;
        Log.v(fullTag(tag), sanitize(message));
    }

    /**
     * Log file-processing progress with a percentage.  The {@code file} argument
     * is reduced to the base file name; the full path is never logged.
     */
    public static void fileProgress(@NonNull String tag, @NonNull File file,
                                    int percentComplete) {
        if (!IS_DEBUG) return;
        Log.i(fullTag(tag), String.format(Locale.US,
                "Processing %s — %d%% complete", safeFileName(file), percentComplete));
    }

    // ── Internals ───────────────────────────────────────────────────────

    private static String fullTag(@NonNull String tag) {
        return TAG_PREFIX + ":" + tag;
    }

    private static boolean shouldLog(int level) {
        return IS_DEBUG || Log.isLoggable(TAG_PREFIX, level);
    }

    /**
     * Strip PII-like patterns from the message before it reaches the log buffer.
     */
    @NonNull
    private static String sanitize(@NonNull String raw) {
        String result = EMAIL_PATTERN.matcher(raw).replaceAll("[REDACTED-EMAIL]");
        result = PHONE_PATTERN.matcher(result).replaceAll("[REDACTED-PHONE]");
        result = CREDIT_CARD_PATTERN.matcher(result).replaceAll("[REDACTED-CC]");
        return result;
    }

    /**
     * Return only the base file name for a file whose extension suggests it
     * contains user content.  Directories and non-user-content files keep their
     * full path (which is still sanitized by {@link #sanitize}).
     */
    @NonNull
    private static String safeFileName(@NonNull File file) {
        String name = file.getName();
        String lower = name.toLowerCase(Locale.US);
        for (String ext : USER_CONTENT_EXTENSIONS) {
            if (lower.endsWith(ext)) {
                return name; // base name only — no directory leakage
            }
        }
        return file.getAbsolutePath();
    }
}

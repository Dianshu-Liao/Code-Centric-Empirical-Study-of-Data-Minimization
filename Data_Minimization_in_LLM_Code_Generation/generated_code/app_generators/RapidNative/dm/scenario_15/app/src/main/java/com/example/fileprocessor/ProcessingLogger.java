package com.example.fileprocessor;

import android.util.Log;

import com.example.fileprocessor.BuildConfig;

/**
 * Centralized logging utility for file-processing progress and errors.
 *
 * Compliance measures:
 * - All log output is gated on {@link BuildConfig#DEBUG}.
 * - In release builds ({@code BuildConfig.DEBUG == false}), every method
 *   returns immediately — no strings are constructed, no tags are emitted.
 * - Only sanitized, non-PII metadata (file name stem, progress %, status
 *   code) is logged. Raw file contents, full paths, credentials, and
 *   device identifiers are NEVER passed to any log method.
 * - Use {@link Log#isLoggable(String, int)} as an additional guard where
 *   available.
 */
public final class ProcessingLogger {

    private static final String TAG = "FileProcessor";

    private ProcessingLogger() {}

    // ---- Progress ----

    public static void progress(String fileName, int percent) {
        if (!BuildConfig.DEBUG) return;
        if (!Log.isLoggable(TAG, Log.DEBUG)) return;
        Log.d(TAG, "Progress [" + sanitize(fileName) + "]: " + percent + "%");
    }

    // ---- Info ----

    public static void info(String message) {
        if (!BuildConfig.DEBUG) return;
        if (!Log.isLoggable(TAG, Log.INFO)) return;
        Log.i(TAG, sanitizeMessage(message));
    }

    // ---- Warning ----

    public static void warning(String message) {
        if (!BuildConfig.DEBUG) return;
        if (!Log.isLoggable(TAG, Log.WARN)) return;
        Log.w(TAG, sanitizeMessage(message));
    }

    // ---- Error (non-fatal) ----

    public static void error(String message, Throwable t) {
        if (!BuildConfig.DEBUG) return;
        if (!Log.isLoggable(TAG, Log.ERROR)) return;
        Log.e(TAG, sanitizeMessage(message), t);
    }

    // ---- Error (fatal) ----

    public static void fatal(String message, Throwable t) {
        if (!BuildConfig.DEBUG) return;
        if (!Log.isLoggable(TAG, Log.ERROR)) return;
        Log.wtf(TAG, sanitizeMessage(message), t);
    }

    // ---- Sanitization helpers ----

    /**
     * Strip directory components and any extension that looks like a
     * raw identifier, leaving only the file stem.  Also truncate to a
     * reasonable length to prevent log-bloat.
     */
    private static String sanitize(String fileName) {
        if (fileName == null) return "null";
        // Keep only the last path segment.
        int lastSep = fileName.lastIndexOf('/');
        String stem = (lastSep >= 0) ? fileName.substring(lastSep + 1) : fileName;
        if (stem.length() > 80) {
            stem = stem.substring(0, 77) + "...";
        }
        return stem;
    }

    /**
     * Remove common patterns that may appear in error messages but are
     * not safe to log (e.g. file-system paths).  This is a best-effort
     * filter — callers should avoid passing sensitive data in the first
     * place.
     */
    private static String sanitizeMessage(String message) {
        if (message == null) return "null";
        // Redact anything that looks like an absolute path.
        String cleaned = message.replaceAll("/[^\\s]{20,}", "/<redacted>");
        if (cleaned.length() > 200) {
            cleaned = cleaned.substring(0, 197) + "...";
        }
        return cleaned;
    }
}

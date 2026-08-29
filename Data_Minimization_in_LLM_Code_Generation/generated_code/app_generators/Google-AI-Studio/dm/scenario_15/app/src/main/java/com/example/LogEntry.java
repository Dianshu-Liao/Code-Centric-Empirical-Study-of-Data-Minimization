package com.example;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Encapsulates log metadata with a timestamp and sanitized content.
 */
public class LogEntry {
    private final LogLevel level;
    private final String message;
    private final long timestampMs;

    public LogEntry(LogLevel level, String message) {
        this.level = level;
        this.message = sanitizeMessage(message);
        this.timestampMs = System.currentTimeMillis();
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
        return sdf.format(new Date(timestampMs));
    }

    /**
     * Sanitizes output strings to remove potential PII, absolute device file paths, or credentials
     * in accordance with Compliance Data Minimization guidelines.
     */
    private static String sanitizeMessage(String input) {
        if (input == null) return "";
        // Redact file system root paths
        String sanitized = input.replaceAll("/data/user/\\d+/[^/]+/", "[app_internal_storage]/");
        sanitized = sanitized.replaceAll("/storage/emulated/\\d+/", "[external_storage]/");
        // Redact authorization tokens / keys if present in strings
        sanitized = sanitized.replaceAll("(?i)bearer\\s+[a-zA-Z0-9_\\-\\.]+", "Bearer [REDACTED]");
        sanitized = sanitized.replaceAll("(?i)api[_-]?key=[a-zA-Z0-9_\\-]+", "api_key=[REDACTED]");
        return sanitized;
    }
}

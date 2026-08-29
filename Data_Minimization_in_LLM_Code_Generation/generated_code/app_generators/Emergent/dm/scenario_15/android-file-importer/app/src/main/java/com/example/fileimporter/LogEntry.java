package com.example.fileimporter;

/**
 * A single, in-memory log line shown to the user. Held only for the lifetime of
 * the visible session and never persisted (no SharedPreferences / SQLite / file
 * writes), in line with the retention-minimization guidelines.
 */
final class LogEntry {

    enum Level {
        INFO,
        PROGRESS,
        ERROR
    }

    final Level level;
    final String message;
    final long timestamp;

    LogEntry(Level level, String message) {
        this.level = level;
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }
}

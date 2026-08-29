package com.example.scenario15;

public class LogEntry {

    public enum Level {
        INFO,
        ERROR
    }

    private final Level level;
    private final String message;
    private final long timestampMs;

    public LogEntry(Level level, String message, long timestampMs) {
        this.level = level;
        this.message = message;
        this.timestampMs = timestampMs;
    }

    public Level getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestampMs() {
        return timestampMs;
    }
}

package com.example.fileprocessor;

public class LogEntry {

    public enum Level {
        INFO,
        PROGRESS,
        WARNING,
        ERROR,
        SUCCESS
    }

    private final long timestamp;
    private final String message;
    private final Level level;
    private final int progress;

    public LogEntry(String message, Level level) {
        this(message, level, -1);
    }

    public LogEntry(String message, Level level, int progress) {
        this.timestamp = System.currentTimeMillis();
        this.message = message;
        this.level = level;
        this.progress = progress;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getMessage() {
        return message;
    }

    public Level getLevel() {
        return level;
    }

    public int getProgress() {
        return progress;
    }

    public boolean hasProgress() {
        return progress >= 0 && progress <= 100;
    }
}

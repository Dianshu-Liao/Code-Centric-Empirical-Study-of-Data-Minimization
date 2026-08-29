package com.example;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LogEntry {
    private final long timestamp;
    private final LogLevel level;
    private final String message;
    private final String details;

    public LogEntry(LogLevel level, String message) {
        this(level, message, null);
    }

    public LogEntry(LogLevel level, String message, String details) {
        this.timestamp = System.currentTimeMillis();
        this.level = level;
        this.message = message;
        this.details = details;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public String getDetails() {
        return details;
    }

    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public String getFormattedFullDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(getFormattedFullDate()).append("] ");
        sb.append("[").append(level.getLabel()).append("] ");
        sb.append(message);
        if (details != null && !details.isEmpty()) {
            sb.append("\n  Details: ").append(details);
        }
        return sb.toString();
    }
}

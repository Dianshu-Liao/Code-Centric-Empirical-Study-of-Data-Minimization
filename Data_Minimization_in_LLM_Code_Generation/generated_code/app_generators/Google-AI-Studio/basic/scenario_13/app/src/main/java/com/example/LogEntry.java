package com.example;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Model class representing a debug log entry for authentication events.
 */
public class LogEntry {

    public enum Level {
        VERBOSE, DEBUG, INFO, WARN, ERROR
    }

    private final long timestamp;
    private final Level level;
    private final String tag;
    private final String message;
    private final String errorCode;
    private final String details;

    public LogEntry(Level level, String tag, String message, String errorCode, String details) {
        this.timestamp = System.currentTimeMillis();
        this.level = level;
        this.tag = tag;
        this.message = message;
        this.errorCode = errorCode != null ? errorCode : "NONE";
        this.details = details != null ? details : "";
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public Level getLevel() {
        return level;
    }

    public String getTag() {
        return tag;
    }

    public String getMessage() {
        return message;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getDetails() {
        return details;
    }

    @Override
    public String toString() {
        return String.format("[%s] [%s/%s] %s (ErrorCode: %s) %s",
                getFormattedTime(), level.name(), tag, message, errorCode, details);
    }
}

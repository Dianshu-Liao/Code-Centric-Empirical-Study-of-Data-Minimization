package com.example.filelogger;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * A single immutable log line: a level, a message and the time it was created.
 */
public class LogEntry {

    private final LogLevel level;
    private final String message;
    private final long timestamp;

    public LogEntry(LogLevel level, String message) {
        this.level = level;
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public String getFormattedTime() {
        SimpleDateFormat format = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
        return format.format(new Date(timestamp));
    }
}

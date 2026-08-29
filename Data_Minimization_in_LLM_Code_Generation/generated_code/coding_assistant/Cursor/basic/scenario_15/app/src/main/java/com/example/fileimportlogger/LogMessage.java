package com.example.fileimportlogger;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LogMessage {
    public enum Level {
        INFO,
        PROGRESS,
        ERROR
    }

    private static final SimpleDateFormat TIME_FORMAT =
            new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    private final Level level;
    private final String message;
    private final long timestampMillis;

    public LogMessage(Level level, String message) {
        this.level = level;
        this.message = message;
        this.timestampMillis = System.currentTimeMillis();
    }

    public Level getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public String getFormattedTime() {
        return TIME_FORMAT.format(new Date(timestampMillis));
    }
}

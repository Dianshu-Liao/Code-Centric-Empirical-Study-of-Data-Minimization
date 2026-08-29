package com.example;

import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Utility logger for logging authentication events both to Android Logcat and in-memory log queue.
 */
public class AuthLogger {

    private static final String TAG = "AuthLogger";
    private static final AuthLogger instance = new AuthLogger();

    private final List<LogEntry> logQueue = new ArrayList<>();
    private LogListener listener;

    public interface LogListener {
        void onLogAdded(LogEntry entry);
        void onLogsCleared();
    }

    private AuthLogger() {}

    public static AuthLogger getInstance() {
        return instance;
    }

    public void setLogListener(LogListener listener) {
        this.listener = listener;
    }

    public synchronized void verbose(String subTag, String message) {
        log(LogEntry.Level.VERBOSE, subTag, message, null, null);
    }

    public synchronized void debug(String subTag, String message) {
        log(LogEntry.Level.DEBUG, subTag, message, null, null);
    }

    public synchronized void info(String subTag, String message) {
        log(LogEntry.Level.INFO, subTag, message, null, null);
    }

    public synchronized void warn(String subTag, String message, String errorCode, String details) {
        log(LogEntry.Level.WARN, subTag, message, errorCode, details);
    }

    public synchronized void error(String subTag, String message, String errorCode, String details, Throwable throwable) {
        String fullDetails = details != null ? details : "";
        if (throwable != null) {
            fullDetails += "\nException: " + throwable.getClass().getName() + " - " + throwable.getMessage();
            fullDetails += "\nStack trace: " + Log.getStackTraceString(throwable);
        }
        log(LogEntry.Level.ERROR, subTag, message, errorCode, fullDetails);
    }

    private void log(LogEntry.Level level, String subTag, String message, String errorCode, String details) {
        String fullTag = TAG + ":" + subTag;
        String logText = String.format("%s [Code: %s] %s", message, errorCode != null ? errorCode : "N/A", details != null ? details : "");

        switch (level) {
            case VERBOSE:
                Log.v(fullTag, logText);
                break;
            case DEBUG:
                Log.d(fullTag, logText);
                break;
            case INFO:
                Log.i(fullTag, logText);
                break;
            case WARN:
                Log.w(fullTag, logText);
                break;
            case ERROR:
                Log.e(fullTag, logText);
                break;
        }

        LogEntry entry = new LogEntry(level, subTag, message, errorCode, details);
        logQueue.add(0, entry); // Add newest first

        if (listener != null) {
            listener.onLogAdded(entry);
        }
    }

    public synchronized List<LogEntry> getLogs() {
        return Collections.unmodifiableList(new ArrayList<>(logQueue));
    }

    public synchronized void clearLogs() {
        logQueue.clear();
        if (listener != null) {
            listener.onLogsCleared();
        }
        Log.i(TAG, "Debugging log buffer cleared");
    }
}

package com.example;

import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe Central Log Manager adhering to Data Minimization Compliance Rules:
 * - Guards Logcat output via BuildConfig.DEBUG check or Log.isLoggable().
 * - Sanitizes all input strings to redact sensitive device identifiers or credentials.
 * - Implements time-based expiry and item-count limits on in-memory log buffer.
 */
public class LogManager {
    private static final String TAG = "FileImportLogger";
    private static final int MAX_LOG_CAPACITY = 200;
    private static final long LOG_RETENTION_MAX_AGE_MS = 24 * 60 * 60 * 1000L; // 24 hours retention

    private static LogManager instance;
    private final List<LogEntry> logEntries = new CopyOnWriteArrayList<>();
    private final List<LogListener> listeners = new CopyOnWriteArrayList<>();

    public interface LogListener {
        void onLogAdded(LogEntry entry);
        void onLogsCleared();
    }

    private LogManager() {}

    public static synchronized LogManager getInstance() {
        if (instance == null) {
            instance = new LogManager();
        }
        return instance;
    }

    public void addListener(LogListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(LogListener listener) {
        listeners.remove(listener);
    }

    public void log(LogLevel level, String rawMessage) {
        // Enforce time-based retention cleanup before appending
        cleanExpiredLogs();

        LogEntry entry = new LogEntry(level, rawMessage);

        // Limit memory allocation
        if (logEntries.size() >= MAX_LOG_CAPACITY) {
            logEntries.remove(0);
        }
        logEntries.add(entry);

        // Data Minimization: Guard logcat output with BuildConfig.DEBUG
        if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG)) {
            switch (level) {
                case ERROR:
                    Log.e(TAG, entry.getMessage());
                    break;
                case WARNING:
                    Log.w(TAG, entry.getMessage());
                    break;
                case PROGRESS:
                case INFO:
                default:
                    Log.i(TAG, entry.getMessage());
                    break;
            }
        }

        // Notify UI listeners
        for (LogListener listener : listeners) {
            listener.onLogAdded(entry);
        }
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void progress(String message) {
        log(LogLevel.PROGRESS, message);
    }

    public void warning(String message) {
        log(LogLevel.WARNING, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }

    public List<LogEntry> getLogs() {
        cleanExpiredLogs();
        return Collections.unmodifiableList(new ArrayList<>(logEntries));
    }

    public void clearLogs() {
        logEntries.clear();
        for (LogListener listener : listeners) {
            listener.onLogsCleared();
        }
    }

    /**
     * Periodically purges records that exceed retention age limits to prevent unbounded persistence.
     */
    private void cleanExpiredLogs() {
        long cutoffTime = System.currentTimeMillis() - LOG_RETENTION_MAX_AGE_MS;
        Iterator<LogEntry> iterator = logEntries.iterator();
        while (iterator.hasNext()) {
            LogEntry entry = iterator.next();
            if (entry.getTimestampMs() < cutoffTime) {
                logEntries.remove(entry);
            }
        }
    }
}

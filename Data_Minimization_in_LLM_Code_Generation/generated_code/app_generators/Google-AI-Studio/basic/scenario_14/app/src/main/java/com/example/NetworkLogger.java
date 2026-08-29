package com.example;

import android.util.Log;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Logger component to capture and format request/response information for troubleshooting.
 */
public class NetworkLogger {

    private static final String TAG = "NetworkLogger";

    public enum LogType {
        INFO,
        REQUEST,
        RESPONSE,
        ERROR
    }

    public interface LogListener {
        void onLogAdded(LogEntry entry);
        void onLogsCleared();
    }

    public static class LogEntry {
        private final String timestamp;
        private final LogType type;
        private final String tag;
        private final String message;

        public LogEntry(LogType type, String tag, String message) {
            this.timestamp = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(new Date());
            this.type = type;
            this.tag = tag;
            this.message = message;
        }

        public String getTimestamp() {
            return timestamp;
        }

        public LogType getType() {
            return type;
        }

        public String getTag() {
            return tag;
        }

        public String getMessage() {
            return message;
        }

        public String getFormattedLog() {
            return String.format("[%s] [%s/%s]: %s", timestamp, type.name(), tag, message);
        }
    }

    private static NetworkLogger instance;
    private final List<LogEntry> logHistory = new ArrayList<>();
    private final List<LogListener> listeners = new ArrayList<>();

    public static synchronized NetworkLogger getInstance() {
        if (instance == null) {
            instance = new NetworkLogger();
        }
        return instance;
    }

    public void addListener(LogListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(LogListener listener) {
        listeners.remove(listener);
    }

    public synchronized void log(LogType type, String tag, String message) {
        LogEntry entry = new LogEntry(type, tag, message);
        logHistory.add(entry);

        // Also write to Android system Logcat
        switch (type) {
            case REQUEST:
                Log.i(TAG, "-> " + tag + ": " + message);
                break;
            case RESPONSE:
                Log.i(TAG, "<- " + tag + ": " + message);
                break;
            case ERROR:
                Log.e(TAG, "!! " + tag + ": " + message);
                break;
            case INFO:
            default:
                Log.d(TAG, "-- " + tag + ": " + message);
                break;
        }

        for (LogListener listener : listeners) {
            listener.onLogAdded(entry);
        }
    }

    public synchronized List<LogEntry> getLogHistory() {
        return new ArrayList<>(logHistory);
    }

    public synchronized void clearLogs() {
        logHistory.clear();
        for (LogListener listener : listeners) {
            listener.onLogsCleared();
        }
    }
}

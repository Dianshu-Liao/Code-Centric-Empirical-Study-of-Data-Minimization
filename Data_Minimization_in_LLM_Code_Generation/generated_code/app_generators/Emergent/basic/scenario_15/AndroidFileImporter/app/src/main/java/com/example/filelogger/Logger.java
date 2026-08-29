package com.example.filelogger;

import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Central, thread-safe collector for log entries.
 *
 * Any component can push INFO / PROGRESS / SUCCESS / ERROR messages here. A single
 * {@link Listener} (typically the UI) is notified on every new entry so it can render it.
 */
public class Logger {

    private static final String TAG = "FileImporter";

    public interface Listener {
        void onLogEntryAdded(LogEntry entry);
    }

    private final List<LogEntry> entries = Collections.synchronizedList(new ArrayList<LogEntry>());
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public List<LogEntry> getEntries() {
        return entries;
    }

    public void info(String message) {
        add(new LogEntry(LogLevel.INFO, message));
        Log.i(TAG, message);
    }

    public void progress(String message) {
        add(new LogEntry(LogLevel.PROGRESS, message));
        Log.d(TAG, message);
    }

    public void success(String message) {
        add(new LogEntry(LogLevel.SUCCESS, message));
        Log.i(TAG, message);
    }

    public void error(String message) {
        add(new LogEntry(LogLevel.ERROR, message));
        Log.e(TAG, message);
    }

    public void error(String message, Throwable throwable) {
        String full = message + " -> " + throwable.getClass().getSimpleName()
                + ": " + throwable.getMessage();
        add(new LogEntry(LogLevel.ERROR, full));
        Log.e(TAG, message, throwable);
    }

    public void clear() {
        entries.clear();
    }

    private void add(LogEntry entry) {
        entries.add(entry);
        if (listener != null) {
            listener.onLogEntryAdded(entry);
        }
    }
}

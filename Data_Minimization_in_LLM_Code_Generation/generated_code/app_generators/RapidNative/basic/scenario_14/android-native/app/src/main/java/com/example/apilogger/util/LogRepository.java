package com.example.apilogger.util;

import com.example.apilogger.model.ApiLogEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LogRepository {

    private final List<ApiLogEntry> logs = new ArrayList<>();
    private final List<OnLogUpdatedListener> listeners = new ArrayList<>();

    public interface OnLogUpdatedListener {
        void onLogAdded(ApiLogEntry entry);
        void onLogsCleared();
    }

    public void addLog(ApiLogEntry entry) {
        synchronized (logs) {
            logs.add(entry);
        }
        notifyLogAdded(entry);
    }

    public List<ApiLogEntry> getAllLogs() {
        synchronized (logs) {
            return new ArrayList<>(logs);
        }
    }

    public List<ApiLogEntry> getLogsReversed() {
        synchronized (logs) {
            List<ApiLogEntry> reversed = new ArrayList<>(logs);
            Collections.reverse(reversed);
            return reversed;
        }
    }

    public void clear() {
        synchronized (logs) {
            logs.clear();
        }
        notifyLogsCleared();
    }

    public int size() {
        synchronized (logs) {
            return logs.size();
        }
    }

    public void addListener(OnLogUpdatedListener listener) {
        listeners.add(listener);
    }

    public void removeListener(OnLogUpdatedListener listener) {
        listeners.remove(listener);
    }

    private void notifyLogAdded(ApiLogEntry entry) {
        for (OnLogUpdatedListener listener : listeners) {
            listener.onLogAdded(entry);
        }
    }

    private void notifyLogsCleared() {
        for (OnLogUpdatedListener listener : listeners) {
            listener.onLogsCleared();
        }
    }
}

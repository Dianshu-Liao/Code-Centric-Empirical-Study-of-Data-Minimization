package com.example.model;

/**
 * Data holder for user preference settings.
 */
public class UserPreferences {
    private int themeMode; // 0 = System, 1 = Light, 2 = Dark
    private int autoDeleteCompletedDays; // TTL retention period (e.g. 7, 30, 90 days)
    private boolean notificationsEnabled;
    private long lastCleanupTimestamp;

    public int getThemeMode() { return themeMode; }
    public void setThemeMode(int themeMode) { this.themeMode = themeMode; }

    public int getAutoDeleteCompletedDays() { return autoDeleteCompletedDays; }
    public void setAutoDeleteCompletedDays(int autoDeleteCompletedDays) { this.autoDeleteCompletedDays = autoDeleteCompletedDays; }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public long getLastCleanupTimestamp() { return lastCleanupTimestamp; }
    public void setLastCleanupTimestamp(long lastCleanupTimestamp) { this.lastCleanupTimestamp = lastCleanupTimestamp; }
}

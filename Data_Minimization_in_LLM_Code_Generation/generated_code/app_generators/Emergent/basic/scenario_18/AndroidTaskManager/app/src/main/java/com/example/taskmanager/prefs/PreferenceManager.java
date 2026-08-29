package com.example.taskmanager.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.taskmanager.db.TaskDao;
import com.example.taskmanager.model.Task;

/**
 * Wraps {@link SharedPreferences} to persist user preferences locally.
 */
public class PreferenceManager {

    private static final String PREFS_NAME = "user_preferences";

    private static final String KEY_USERNAME = "username";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_NOTIFICATIONS = "notifications_enabled";
    private static final String KEY_SORT_ORDER = "sort_order";
    private static final String KEY_DEFAULT_PRIORITY = "default_priority";

    private final SharedPreferences prefs;

    public PreferenceManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public void setUsername(String username) {
        prefs.edit().putString(KEY_USERNAME, username).apply();
    }

    public boolean isDarkModeEnabled() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public boolean areNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }

    public String getSortOrder() {
        return prefs.getString(KEY_SORT_ORDER, TaskDao.SORT_BY_CREATED);
    }

    public void setSortOrder(String sortOrder) {
        prefs.edit().putString(KEY_SORT_ORDER, sortOrder).apply();
    }

    public int getDefaultPriority() {
        return prefs.getInt(KEY_DEFAULT_PRIORITY, Task.PRIORITY_MEDIUM);
    }

    public void setDefaultPriority(int priority) {
        prefs.edit().putInt(KEY_DEFAULT_PRIORITY, priority).apply();
    }
}

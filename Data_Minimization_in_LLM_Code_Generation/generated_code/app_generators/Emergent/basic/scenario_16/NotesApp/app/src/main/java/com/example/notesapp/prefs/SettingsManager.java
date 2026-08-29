package com.example.notesapp.prefs;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Wrapper around SharedPreferences that stores local app settings.
 */
public class SettingsManager {

    private static final String PREFS_NAME = "app_settings";

    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_SORT_ASCENDING = "sort_ascending";
    private static final String KEY_USER_NAME = "user_name";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public boolean isSortAscending() {
        return prefs.getBoolean(KEY_SORT_ASCENDING, false);
    }

    public void setSortAscending(boolean ascending) {
        prefs.edit().putBoolean(KEY_SORT_ASCENDING, ascending).apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }
}

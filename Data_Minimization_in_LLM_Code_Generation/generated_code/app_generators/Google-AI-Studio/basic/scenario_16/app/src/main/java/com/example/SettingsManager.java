package com.example;

import android.content.Context;
import android.content.SharedPreferences;

public class SettingsManager {
    private static final String PREF_NAME = "app_settings";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_FONT_SIZE = "font_size"; // "small", "medium", "large"
    private static final String KEY_SORT_ORDER = "sort_order"; // "date_desc", "date_asc", "title_asc"

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean darkMode) {
        prefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply();
    }

    public String getFontSize() {
        return prefs.getString(KEY_FONT_SIZE, "medium");
    }

    public void setFontSize(String fontSize) {
        prefs.edit().putString(KEY_FONT_SIZE, fontSize).apply();
    }

    public String getSortOrder() {
        return prefs.getString(KEY_SORT_ORDER, "date_desc");
    }

    public void setSortOrder(String sortOrder) {
        prefs.edit().putString(KEY_SORT_ORDER, sortOrder).apply();
    }
}

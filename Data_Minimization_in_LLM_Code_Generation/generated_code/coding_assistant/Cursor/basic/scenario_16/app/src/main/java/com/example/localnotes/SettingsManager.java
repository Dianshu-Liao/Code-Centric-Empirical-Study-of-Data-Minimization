package com.example.localnotes;

import android.content.Context;
import android.content.SharedPreferences;

public class SettingsManager {
    private static final String PREFS = "app_settings";
    private static final String KEY_TEXT_SIZE_SP = "text_size_sp";
    private static final String KEY_SORT_NEWEST_FIRST = "sort_newest_first";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public int getTextSizeSp() {
        return prefs.getInt(KEY_TEXT_SIZE_SP, 16);
    }

    public void setTextSizeSp(int size) {
        prefs.edit().putInt(KEY_TEXT_SIZE_SP, size).apply();
    }

    public boolean isSortNewestFirst() {
        return prefs.getBoolean(KEY_SORT_NEWEST_FIRST, true);
    }

    public void setSortNewestFirst(boolean newestFirst) {
        prefs.edit().putBoolean(KEY_SORT_NEWEST_FIRST, newestFirst).apply();
    }
}

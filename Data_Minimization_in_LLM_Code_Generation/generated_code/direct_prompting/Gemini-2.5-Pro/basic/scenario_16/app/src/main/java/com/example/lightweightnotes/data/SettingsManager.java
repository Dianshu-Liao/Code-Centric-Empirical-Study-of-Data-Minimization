package com.example.lightweightnotes.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

public class SettingsManager {
    public static final String KEY_THEME = "theme_preference";
    private final SharedPreferences sharedPreferences;

    public SettingsManager(Context context) {
        this.sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
    }

    public String getTheme() {
        return sharedPreferences.getString(KEY_THEME, "system");
    }
}

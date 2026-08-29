package com.example.minnotes.data;

import android.content.Context;
import android.content.SharedPreferences;

public class SettingsRepository {

    private static final String PREFS = "settings";
    private static final String KEY_TEXT_SIZE_SP = "text_size_sp";

    private final SharedPreferences prefs;

    public SettingsRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public float getTextSizeSp() {
        return prefs.getFloat(KEY_TEXT_SIZE_SP, 16f);
    }

    public void setTextSizeSp(float sizeSp) {
        prefs.edit().putFloat(KEY_TEXT_SIZE_SP, sizeSp).apply();
    }
}

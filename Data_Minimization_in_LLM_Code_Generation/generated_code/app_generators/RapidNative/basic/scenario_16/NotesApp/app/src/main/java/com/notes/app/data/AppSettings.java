package com.notes.app.data;

import android.content.Context;
import android.content.SharedPreferences;

public class AppSettings {

    private static final String PREFS_NAME = "notes_prefs";
    private static final String KEY_SORT_BY = "sort_by";
    private static final String KEY_SORT_ORDER = "sort_order";
    private static final String KEY_DEFAULT_COLOR = "default_color";

    public static final String SORT_UPDATED_AT = "updated_at";
    public static final String SORT_CREATED_AT = "created_at";
    public static final String SORT_TITLE = "title";

    public static final String ORDER_DESC = "DESC";
    public static final String ORDER_ASC = "ASC";

    private final SharedPreferences prefs;

    public AppSettings(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getSortBy() {
        return prefs.getString(KEY_SORT_BY, SORT_UPDATED_AT);
    }

    public void setSortBy(String sortBy) {
        prefs.edit().putString(KEY_SORT_BY, sortBy).apply();
    }

    public String getSortOrder() {
        return prefs.getString(KEY_SORT_ORDER, ORDER_DESC);
    }

    public void setSortOrder(String order) {
        prefs.edit().putString(KEY_SORT_ORDER, order).apply();
    }

    public int getDefaultColor() {
        return prefs.getInt(KEY_DEFAULT_COLOR, 0xFFFFF9E6);
    }

    public void setDefaultColor(int color) {
        prefs.edit().putInt(KEY_DEFAULT_COLOR, color).apply();
    }
}

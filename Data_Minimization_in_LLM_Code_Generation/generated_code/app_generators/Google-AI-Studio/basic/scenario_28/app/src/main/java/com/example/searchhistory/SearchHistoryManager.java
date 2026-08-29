package com.example.searchhistory;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SearchHistoryManager {
    private static final String PREF_NAME = "search_history_prefs";
    private static final String KEY_HISTORY = "key_search_history";
    private static final String DELIMITER = "%,%";
    private static final int MAX_HISTORY_SIZE = 10;

    private final SharedPreferences preferences;

    public SearchHistoryManager(Context context) {
        this.preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public List<String> getSearchHistory() {
        String historyString = preferences.getString(KEY_HISTORY, "");
        if (TextUtils.isEmpty(historyString)) {
            return new ArrayList<>();
        }
        String[] items = historyString.split(DELIMITER);
        return new ArrayList<>(Arrays.asList(items));
    }

    public void addSearchQuery(String query) {
        if (TextUtils.isEmpty(query)) {
            return;
        }
        query = query.trim();
        List<String> history = getSearchHistory();
        
        history.remove(query);
        history.add(0, query);

        if (history.size() > MAX_HISTORY_SIZE) {
            history = history.subList(0, MAX_HISTORY_SIZE);
        }

        saveHistory(history);
    }

    public void removeSearchQuery(String query) {
        List<String> history = getSearchHistory();
        if (history.remove(query)) {
            saveHistory(history);
        }
    }

    public void clearHistory() {
        preferences.edit().remove(KEY_HISTORY).apply();
    }

    private void saveHistory(List<String> history) {
        String historyString = TextUtils.join(DELIMITER, history);
        preferences.edit().putString(KEY_HISTORY, historyString).apply();
    }
}

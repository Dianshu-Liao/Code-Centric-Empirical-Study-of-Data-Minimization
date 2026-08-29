package com.example.searchhistory;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchHistoryManager {

    private static final String PREFS_NAME = "SearchHistoryPrefs";
    private static final String HISTORY_KEY = "SearchHistory";
    private final SharedPreferences sharedPreferences;

    public SearchHistoryManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void addSearchTerm(String term) {
        if (term == null || term.trim().isEmpty()) {
            return;
        }
        // Using a Set automatically handles duplicates
        Set<String> history = new HashSet<>(sharedPreferences.getStringSet(HISTORY_KEY, new HashSet<>()));
        history.add(term);

        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putStringSet(HISTORY_KEY, history);
        editor.apply();
    }

    public List<String> getSearchHistory() {
        Set<String> historySet = sharedPreferences.getStringSet(HISTORY_KEY, new HashSet<>());
        List<String> historyList = new ArrayList<>(historySet);
        // Sort reverse alphabetically for demonstration (newest might be better in a real app)
        Collections.sort(historyList, Collections.reverseOrder());
        return historyList;
    }
}

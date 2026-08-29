package com.example.searchhistorycache;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchHistoryStore {

    private static final String PREF_NAME = "search_history_prefs";
    private static final String KEY_HISTORY = "history_items";
    private static final int MAX_HISTORY = 20;

    private final SharedPreferences sharedPreferences;

    public SearchHistoryStore(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public synchronized void saveSearch(String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty()) {
            return;
        }

        List<String> history = getMutableHistory();
        history.remove(normalized);
        history.add(0, normalized);

        if (history.size() > MAX_HISTORY) {
            history = new ArrayList<>(history.subList(0, MAX_HISTORY));
        }

        persist(history);
    }

    public synchronized List<String> getHistory() {
        return Collections.unmodifiableList(getMutableHistory());
    }

    public synchronized void clearHistory() {
        sharedPreferences.edit().remove(KEY_HISTORY).apply();
    }

    private List<String> getMutableHistory() {
        String json = sharedPreferences.getString(KEY_HISTORY, "[]");
        List<String> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty()) {
                    list.add(value);
                }
            }
        } catch (JSONException ignored) {
            // If parsing fails, return an empty list.
        }
        return list;
    }

    private void persist(List<String> history) {
        JSONArray array = new JSONArray();
        for (String item : history) {
            array.put(item);
        }
        sharedPreferences.edit().putString(KEY_HISTORY, array.toString()).apply();
    }
}

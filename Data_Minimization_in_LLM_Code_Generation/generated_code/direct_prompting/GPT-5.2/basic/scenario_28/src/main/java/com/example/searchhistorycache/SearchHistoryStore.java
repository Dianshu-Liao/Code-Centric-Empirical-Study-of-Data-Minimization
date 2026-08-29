package com.example.searchhistorycache;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lightweight search history cache using SharedPreferences.
 * - Deduplicates entries (case-insensitive)
 * - Keeps most recent first
 * - Enforces max size
 */
public class SearchHistoryStore {

    private static final String PREFS = "search_history_prefs";
    private static final String KEY_HISTORY_JSON = "history_json";
    private static final int MAX_ITEMS = 30;

    private final SharedPreferences prefs;

    public SearchHistoryStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized void add(String query) {
        if (query == null) return;
        String q = query.trim();
        if (q.isEmpty()) return;

        List<String> current = getAllInternal();

        // Remove existing (case-insensitive)
        int existingIndex = -1;
        for (int i = 0; i < current.size(); i++) {
            if (current.get(i).equalsIgnoreCase(q)) {
                existingIndex = i;
                break;
            }
        }
        if (existingIndex >= 0) current.remove(existingIndex);

        // Add to front
        current.add(0, q);

        // Trim
        if (current.size() > MAX_ITEMS) {
            current = current.subList(0, MAX_ITEMS);
        }

        saveInternal(current);
    }

    public synchronized void remove(String query) {
        if (query == null) return;
        String q = query.trim();
        if (q.isEmpty()) return;

        List<String> current = getAllInternal();
        for (int i = 0; i < current.size(); i++) {
            if (current.get(i).equalsIgnoreCase(q)) {
                current.remove(i);
                break;
            }
        }
        saveInternal(current);
    }

    public synchronized List<String> getAll() {
        return new ArrayList<>(getAllInternal());
    }

    public synchronized void clear() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply();
    }

    private List<String> getAllInternal() {
        String json = prefs.getString(KEY_HISTORY_JSON, "[]");
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "").trim();
                if (!s.isEmpty()) out.add(s);
            }
        } catch (JSONException ignored) {
            // If corrupted, reset
        }

        // Ensure uniqueness while preserving order (defensive)
        Set<String> seenLower = new LinkedHashSet<>();
        List<String> unique = new ArrayList<>();
        for (String s : out) {
            String key = s.toLowerCase();
            if (seenLower.add(key)) unique.add(s);
        }
        return unique;
    }

    private void saveInternal(List<String> list) {
        JSONArray arr = new JSONArray();
        for (String s : list) arr.put(s);
        prefs.edit().putString(KEY_HISTORY_JSON, arr.toString()).apply();
    }
}

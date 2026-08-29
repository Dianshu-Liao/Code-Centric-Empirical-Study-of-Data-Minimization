package com.example.draftsaver;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class DraftManager {

    private static final String PREFS_NAME = "DraftSaverPrefs";
    private static final String DRAFTS_KEY = "message_drafts";

    public static void saveDrafts(Context context, List<String> drafts) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        JSONArray jsonArray = new JSONArray(drafts);
        editor.putString(DRAFTS_KEY, jsonArray.toString());
        editor.apply();
    }

    public static List<String> loadDrafts(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(DRAFTS_KEY, null);
        List<String> drafts = new ArrayList<>();

        if (json != null) {
            try {
                JSONArray jsonArray = new JSONArray(json);
                for (int i = 0; i < jsonArray.length(); i++) {
                    drafts.add(jsonArray.getString(i));
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return drafts;
    }
}

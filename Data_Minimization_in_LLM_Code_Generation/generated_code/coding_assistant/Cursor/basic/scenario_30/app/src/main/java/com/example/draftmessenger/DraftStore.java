package com.example.draftmessenger;

import android.content.Context;
import android.content.SharedPreferences;

public class DraftStore {
    private static final String PREFS_NAME = "draft_prefs";
    private static final String KEY_DRAFT = "key_draft";

    private final SharedPreferences sharedPreferences;

    public DraftStore(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveDraft(String message) {
        sharedPreferences.edit().putString(KEY_DRAFT, message).apply();
    }

    public String loadDraft() {
        return sharedPreferences.getString(KEY_DRAFT, "");
    }

    public void clearDraft() {
        sharedPreferences.edit().remove(KEY_DRAFT).apply();
    }
}

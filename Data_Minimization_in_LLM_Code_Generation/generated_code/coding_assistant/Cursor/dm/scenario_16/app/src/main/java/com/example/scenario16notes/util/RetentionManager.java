package com.example.scenario16notes.util;

import android.content.Context;

import com.example.scenario16notes.data.NotesRepository;

public final class RetentionManager {
    private RetentionManager() {
    }

    public static void cleanupExpiredNotes(Context context) {
        NotesRepository repository = new NotesRepository(context.getApplicationContext());
        repository.deleteExpired(System.currentTimeMillis());
    }
}

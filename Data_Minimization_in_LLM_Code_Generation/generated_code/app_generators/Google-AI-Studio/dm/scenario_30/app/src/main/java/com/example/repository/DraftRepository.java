package com.example.repository;

import android.content.Context;
import android.util.Log;

import com.example.BuildConfig;
import com.example.db.DraftDatabaseHelper;
import com.example.model.DraftMessage;

import java.util.List;

/**
 * Repository layer for local draft message management.
 * Enforces data minimization retention windows, input handling, and secure logging.
 */
public class DraftRepository {

    private static final String TAG = "DraftRepository";

    // Default retention window: 24 hours (86,400,000 milliseconds)
    public static final long DEFAULT_RETENTION_MS = 24 * 60 * 60 * 1000L;

    private final DraftDatabaseHelper dbHelper;

    public DraftRepository(Context context) {
        this.dbHelper = new DraftDatabaseHelper(context.getApplicationContext());
    }

    /**
     * Save a draft locally with retention window.
     */
    public long saveDraft(String recipient, String subject, String body) {
        // Redact PII in log output; log operational counts only
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Saving local draft. Body length: " + (body != null ? body.length() : 0));
        }
        return dbHelper.insertDraft(recipient, subject, body, DEFAULT_RETENTION_MS);
    }

    /**
     * Retrieve active drafts up to max count.
     */
    public List<DraftMessage> getActiveDrafts(int maxCount) {
        return dbHelper.getActiveDrafts(maxCount);
    }

    /**
     * Delete a single draft by ID.
     */
    public boolean deleteDraft(long id) {
        return dbHelper.deleteDraft(id);
    }

    /**
     * Purges expired drafts following data minimization guidelines.
     */
    public int purgeExpiredDrafts() {
        return dbHelper.purgeExpiredDrafts();
    }

    /**
     * Purges all local drafts (triggered on user reset or logout).
     */
    public void clearAllLocalData() {
        dbHelper.deleteAllDrafts();
    }
}

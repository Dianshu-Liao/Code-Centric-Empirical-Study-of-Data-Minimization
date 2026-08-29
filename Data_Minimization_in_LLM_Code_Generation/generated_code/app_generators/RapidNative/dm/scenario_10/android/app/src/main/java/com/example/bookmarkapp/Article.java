package com.example.bookmarkapp;

import android.content.ContentValues;
import android.database.Cursor;

import java.util.UUID;

/**
 * Represents a single bookmarked article.
 * Only fields strictly required for the bookmark feature are stored.
 * No PII, device identifiers, or unrelated attributes.
 */
public class Article {
    // Scoped identifier — resettable, not a hardware ID
    public final String id;
    public final String title;
    public final String url;
    public final String summary;
    public final long savedAtMillis;
    public final String remoteId; // server-assigned id after sync, nullable

    // Database column names — whitelisted projection only
    public static final String TABLE_NAME = "articles";
    public static final String COL_ID = "id";
    public static final String COL_TITLE = "title";
    public static final String COL_URL = "url";
    public static final String COL_SUMMARY = "summary";
    public static final String COL_SAVED_AT = "saved_at";
    public static final String COL_REMOTE_ID = "remote_id";

    public static final String[] ALL_COLUMNS = {
            COL_ID, COL_TITLE, COL_URL, COL_SUMMARY, COL_SAVED_AT, COL_REMOTE_ID
    };

    public Article(String id, String title, String url, String summary,
                   long savedAtMillis, String remoteId) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.summary = summary;
        this.savedAtMillis = savedAtMillis;
        this.remoteId = remoteId;
    }

    public static Article createNew(String title, String url, String summary) {
        return new Article(
                UUID.randomUUID().toString(),
                title,
                url,
                summary,
                System.currentTimeMillis(),
                null
        );
    }

    public ContentValues toContentValues() {
        ContentValues cv = new ContentValues();
        cv.put(COL_ID, id);
        cv.put(COL_TITLE, title);
        cv.put(COL_URL, url);
        cv.put(COL_SUMMARY, summary);
        cv.put(COL_SAVED_AT, savedAtMillis);
        if (remoteId != null) cv.put(COL_REMOTE_ID, remoteId);
        return cv;
    }

    public static Article fromCursor(Cursor c) {
        int idxId = c.getColumnIndex(COL_ID);
        int idxTitle = c.getColumnIndex(COL_TITLE);
        int idxUrl = c.getColumnIndex(COL_URL);
        int idxSummary = c.getColumnIndex(COL_SUMMARY);
        int idxSavedAt = c.getColumnIndex(COL_SAVED_AT);
        int idxRemoteId = c.getColumnIndex(COL_REMOTE_ID);

        return new Article(
                idxId >= 0 ? c.getString(idxId) : "",
                idxTitle >= 0 ? c.getString(idxTitle) : "",
                idxUrl >= 0 ? c.getString(idxUrl) : "",
                idxSummary >= 0 ? c.getString(idxSummary) : "",
                idxSavedAt >= 0 ? c.getLong(idxSavedAt) : 0L,
                idxRemoteId >= 0 ? c.getString(idxRemoteId) : null
        );
    }
}

package com.example.searchhistory.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.searchhistory.BuildConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLiteOpenHelper for the search history database.
 *
 * Data Minimization practices:
 * - Uses SQLiteQueryBuilder with setProjectionMap() for column whitelisting.
 * - setStrict(true) is enforced to reject unknown columns.
 * - All queries use explicit projections — never SELECT *.
 * - LIMIT clauses bound result sizes.
 * - Time-based expiry cleanup runs on every open.
 * - Logging is guarded by BuildConfig.DEBUG.
 */
public final class SearchHistoryDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "SearchHistoryDbHelper";
    private static final String DATABASE_NAME = "search_history.db";
    private static final int DATABASE_VERSION = 1;

    private static SearchHistoryDbHelper sInstance;

    // --- Projection map for SQLiteQueryBuilder column whitelisting ---
    private final HashMap<String, String> mProjectionMap;

    /**
     * Thread-safe singleton via synchronized block.
     * Uses application context to avoid memory leaks.
     */
    public static synchronized SearchHistoryDbHelper getInstance(@NonNull Context context) {
        if (sInstance == null) {
            sInstance = new SearchHistoryDbHelper(context.getApplicationContext());
        }
        return sInstance;
    }

    private SearchHistoryDbHelper(@NonNull Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        mProjectionMap = buildProjectionMap();
    }

    /**
     * Build explicit column projection map.
     * Only columns defined here are allowed through SQLiteQueryBuilder.
     */
    private static HashMap<String, String> buildProjectionMap() {
        HashMap<String, String> map = new HashMap<>();
        map.put(SearchHistoryContract.SearchHistoryEntry._ID,
                SearchHistoryContract.SearchHistoryEntry._ID);
        map.put(SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY,
                SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY);
        map.put(SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP,
                SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP);
        map.put(SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT,
                SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT);
        return map;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        final String SQL_CREATE_TABLE =
                "CREATE TABLE " + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME + " ("
                        + SearchHistoryContract.SearchHistoryEntry._ID
                        + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY
                        + " TEXT NOT NULL, "
                        + SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP
                        + " INTEGER NOT NULL, "
                        + SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT
                        + " INTEGER NOT NULL)";
        db.execSQL(SQL_CREATE_TABLE);

        // Index on timestamp for efficient ordering and expiry queries
        db.execSQL("CREATE INDEX idx_search_history_timestamp ON "
                + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME + "("
                + SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP + " DESC)");

        // Index on expires_at for efficient cleanup queries
        db.execSQL("CREATE INDEX idx_search_history_expires ON "
                + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME + "("
                + SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Simple drop and recreate for version 1; use ALTER in production migrations
        db.execSQL("DROP TABLE IF EXISTS "
                + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME);
        onCreate(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable foreign keys (future-proofing)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            db.setForeignKeyConstraintsEnabled(true);
        }
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // Enforce retention policy on every database open
        purgeExpiredEntries(db);
        enforceMaxEntries(db);
    }

    // ---------------------------------------------------------------
    // Public API — all use explicit projections and LIMIT clauses
    // ---------------------------------------------------------------

    /**
     * Insert a search query into history.
     * Deduplicates: if the same query exists, updates its timestamp instead.
     *
     * @param query The user's search query (sanitized internally).
     */
    public void insertOrUpdateSearch(@NonNull String query) {
        if (query.trim().isEmpty()) return;

        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();

        // Check for existing entry with same query (case-insensitive dedup)
        String selection = SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY + " = ? COLLATE NOCASE";
        String[] selectionArgs = { query.trim() };

        Cursor cursor = null;
        try {
            cursor = db.query(
                    SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                    new String[]{ SearchHistoryContract.SearchHistoryEntry._ID },
                    selection,
                    selectionArgs,
                    null, null, null,
                    "1" // LIMIT 1
            );

            if (cursor != null && cursor.moveToFirst()) {
                // Update existing entry timestamp and expiry
                long id = cursor.getLong(0);
                ContentValues updateValues = new ContentValues();
                updateValues.put(SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP, now);
                updateValues.put(SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT,
                        now + SearchHistoryContract.SearchHistoryEntry.DEFAULT_RETENTION_MS);
                db.update(
                        SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                        updateValues,
                        SearchHistoryContract.SearchHistoryEntry._ID + " = ?",
                        new String[]{ String.valueOf(id) }
                );
                if (BuildConfig.DEBUG_LOG) {
                    Log.d(TAG, "Updated existing search entry id=" + id);
                }
            } else {
                // Insert new entry
                ContentValues values = SearchHistoryContract.SearchHistoryEntry
                        .buildContentValues(query, now);
                db.insertOrThrow(SearchHistoryContract.SearchHistoryEntry.TABLE_NAME, null, values);
                if (BuildConfig.DEBUG_LOG) {
                    Log.d(TAG, "Inserted new search entry");
                }
            }
        } finally {
            if (cursor != null) cursor.close();
        }

        // Enforce max entries after insert
        enforceMaxEntries(db);
    }

    /**
     * Retrieve recent search history with explicit projection and LIMIT.
     *
     * @param limit Maximum number of results (bounded to MAX_HISTORY_ENTRIES).
     * @return List of query strings ordered by recency (newest first).
     */
    @NonNull
    public List<String> getRecentSearches(int limit) {
        List<String> results = new ArrayList<>();
        int boundedLimit = Math.min(limit, SearchHistoryContract.SearchHistoryEntry.MAX_HISTORY_ENTRIES);

        SQLiteDatabase db = getReadableDatabase();

        // Use SQLiteQueryBuilder with strict column whitelisting
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(SearchHistoryContract.SearchHistoryEntry.TABLE_NAME);
        qb.setProjectionMap(mProjectionMap);        // Column whitelist
        qb.setStrict(true);                          // Reject unknown columns

        String[] projection = {
                SearchHistoryContract.SearchHistoryEntry._ID,
                SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY,
                SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP
        };

        String sortOrder = SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP + " DESC";
        String limitClause = String.valueOf(boundedLimit);

        // Use query() with explicit projection, sort, and LIMIT — never SELECT *
        Cursor cursor = qb.query(db, projection, null, null, null, null, sortOrder, limitClause);

        try {
            int queryIndex = cursor.getColumnIndexOrThrow(
                    SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY);
            while (cursor.moveToNext()) {
                results.add(cursor.getString(queryIndex));
            }
        } finally {
            cursor.close();
        }

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Retrieved " + results.size() + " recent searches (limit=" + boundedLimit + ")");
        }

        return results;
    }

    /**
     * Delete all search history entries.
     * Triggered on user-initiated "Clear History" action.
     */
    public int clearAllHistory() {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(
                SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                null, null
        );
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Cleared all search history: " + deleted + " entries deleted");
        }
        return deleted;
    }

    /**
     * Delete a specific search history entry by query text.
     */
    public int deleteEntry(@NonNull String query) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = SearchHistoryContract.SearchHistoryEntry.COLUMN_QUERY + " = ?";
        String[] whereArgs = { query };
        int deleted = db.delete(
                SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                whereClause, whereArgs
        );
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Deleted entry for query='" + query + "': " + deleted + " rows affected");
        }
        return deleted;
    }

    // ---------------------------------------------------------------
    // Retention Policy — time-based expiry and FIFO eviction
    // ---------------------------------------------------------------

    /**
     * Purge all entries past their expiry timestamp.
     * Systematic retention policy: audits the database on every open.
     */
    private void purgeExpiredEntries(SQLiteDatabase db) {
        String whereClause = SearchHistoryContract.SearchHistoryEntry.COLUMN_EXPIRES_AT + " < ?";
        String[] whereArgs = { String.valueOf(System.currentTimeMillis()) };
        int purged = db.delete(
                SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                whereClause, whereArgs
        );
        if (BuildConfig.DEBUG_LOG && purged > 0) {
            Log.d(TAG, "Purged " + purged + " expired search history entries");
        }
    }

    /**
     * Enforce maximum entry count by deleting oldest entries (FIFO eviction).
     */
    private void enforceMaxEntries(SQLiteDatabase db) {
        int count = countEntries(db);
        int max = SearchHistoryContract.SearchHistoryEntry.MAX_HISTORY_ENTRIES;

        if (count > max) {
            int excess = count - max;
            // Delete the oldest entries beyond the limit
            String sql = "DELETE FROM "
                    + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME
                    + " WHERE " + SearchHistoryContract.SearchHistoryEntry._ID
                    + " IN (SELECT " + SearchHistoryContract.SearchHistoryEntry._ID
                    + " FROM " + SearchHistoryContract.SearchHistoryEntry.TABLE_NAME
                    + " ORDER BY " + SearchHistoryContract.SearchHistoryEntry.COLUMN_TIMESTAMP
                    + " ASC LIMIT ?)";
            db.execSQL(sql, new Object[]{ excess });
            if (BuildConfig.DEBUG_LOG) {
                Log.d(TAG, "FIFO eviction: removed " + excess + " oldest entries");
            }
        }
    }

    private int countEntries(SQLiteDatabase db) {
        // Use explicit projection — only request _ID, not the entire row
        Cursor cursor = db.query(
                SearchHistoryContract.SearchHistoryEntry.TABLE_NAME,
                new String[]{ "COUNT(" + SearchHistoryContract.SearchHistoryEntry._ID + ")" },
                null, null, null, null, null
        );
        try {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            cursor.close();
        }
    }
}

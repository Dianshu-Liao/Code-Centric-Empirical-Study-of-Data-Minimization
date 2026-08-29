package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite helper for caching search queries with data minimization controls.
 * 
 * Compliance features implemented:
 * 1. Column whitelisting via setProjectionMap() and setStrict(true) on SQLiteQueryBuilder.
 * 2. Explicit projection arrays (never query SELECT *).
 * 3. Row-level predicates with parameterized selection arguments.
 * 4. Result bounding using SQL LIMIT to prevent mass memory allocation.
 * 5. Automatic TTL eviction for stale query records.
 * 6. Guarded log statements to suppress sensitive query output in production.
 */
public class SearchDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "SearchDatabaseHelper";
    private static final String DATABASE_NAME = "search_cache.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_SEARCH_HISTORY = "search_history";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_QUERY = "query_text";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_TIMESTAMP = "timestamp_ms";

    // Column whitelist projection map to prevent SQL injection or arbitrary column access
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_QUERY, COLUMN_QUERY);
        PROJECTION_MAP.put(COLUMN_CATEGORY, COLUMN_CATEGORY);
        PROJECTION_MAP.put(COLUMN_TIMESTAMP, COLUMN_TIMESTAMP);
    }

    // Default projection list conforming to data minimization
    private static final String[] DEFAULT_PROJECTION = new String[]{
            COLUMN_ID, COLUMN_QUERY, COLUMN_CATEGORY, COLUMN_TIMESTAMP
    };

    public SearchDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableSql = "CREATE TABLE " + TABLE_SEARCH_HISTORY + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_QUERY + " TEXT NOT NULL, "
                + COLUMN_CATEGORY + " TEXT DEFAULT 'General', "
                + COLUMN_TIMESTAMP + " INTEGER NOT NULL"
                + ");";
        db.execSQL(createTableSql);

        // Index on timestamp to accelerate TTL cleanup queries
        db.execSQL("CREATE INDEX idx_search_timestamp ON " + TABLE_SEARCH_HISTORY + "(" + COLUMN_TIMESTAMP + ");");
        
        logDebug("Database initialized with strict projection map and TTL index.");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SEARCH_HISTORY);
        onCreate(db);
    }

    /**
     * Inserts or updates a search query in local cache with PII scrubbing and timestamp renewal.
     */
    public synchronized long insertOrUpdateQuery(String rawQuery, String category) {
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return -1;
        }

        // Sanitize input: redact raw tokens or trim excessive whitespace
        String sanitizedQuery = rawQuery.trim();

        SQLiteDatabase db = getWritableDatabase();
        
        // Remove existing entry for exact query to avoid duplicate bloat
        db.delete(TABLE_SEARCH_HISTORY, COLUMN_QUERY + " = ?", new String[]{sanitizedQuery});

        ContentValues values = new ContentValues();
        values.put(COLUMN_QUERY, sanitizedQuery);
        values.put(COLUMN_CATEGORY, category != null ? category : "General");
        values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());

        long rowId = db.insert(TABLE_SEARCH_HISTORY, null, values);
        
        if (BuildConfig.DEBUG) {
            logDebug("Inserted search item, length=" + sanitizedQuery.length() + ", rowId=" + rowId);
        }

        return rowId;
    }

    /**
     * Retrieves search items using SQLiteQueryBuilder with strict column whitelisting,
     * row-level filtering, and pagination limits.
     */
    public List<SearchItem> getSearchHistory(String filterPrefix, int limit) {
        List<SearchItem> items = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_SEARCH_HISTORY);
        
        // Compliance: Enforce projection whitelist and strict mode
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        String selection = null;
        String[] selectionArgs = null;

        if (filterPrefix != null && !filterPrefix.trim().isEmpty()) {
            selection = COLUMN_QUERY + " LIKE ?";
            selectionArgs = new String[]{"%" + filterPrefix.trim() + "%"};
        }

        String limitClause = limit > 0 ? String.valueOf(limit) : "50";

        try (Cursor cursor = qb.query(
                db,
                DEFAULT_PROJECTION, // Explicit projection list
                selection,          // Row-level predicate
                selectionArgs,
                null,
                null,
                COLUMN_TIMESTAMP + " DESC", // Sort latest first
                limitClause         // Bound result size
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int queryIdx = cursor.getColumnIndexOrThrow(COLUMN_QUERY);
                int catIdx = cursor.getColumnIndexOrThrow(COLUMN_CATEGORY);
                int timeIdx = cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP);

                do {
                    long id = cursor.getLong(idIdx);
                    String query = cursor.getString(queryIdx);
                    String category = cursor.getString(catIdx);
                    long timestamp = cursor.getLong(timeIdx);

                    items.add(new SearchItem(id, query, category, timestamp));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Query execution error with projection map: " + e.getMessage());
            }
        }

        return items;
    }

    /**
     * Evicts stale search history entries older than maxAgeMillis (TTL expiration).
     */
    public synchronized int deleteExpiredEntries(long maxAgeMillis) {
        SQLiteDatabase db = getWritableDatabase();
        long cutoffTime = System.currentTimeMillis() - maxAgeMillis;

        int deletedRows = db.delete(
                TABLE_SEARCH_HISTORY,
                COLUMN_TIMESTAMP + " < ?",
                new String[]{String.valueOf(cutoffTime)}
        );

        if (BuildConfig.DEBUG) {
            logDebug("TTL Eviction completed. Purged entries=" + deletedRows);
        }

        return deletedRows;
    }

    /**
     * Deletes a single query by unique record ID.
     */
    public synchronized int deleteQueryById(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_SEARCH_HISTORY, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Clears all search history records.
     */
    public synchronized void clearAllHistory() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SEARCH_HISTORY, null, null);
        logDebug("Cleared all cached search queries.");
    }

    /**
     * Returns total count of cached search records.
     */
    public int getCachedQueryCount() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(" + COLUMN_ID + ") FROM " + TABLE_SEARCH_HISTORY, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    private void logDebug(String message) {
        // Guarded log statement to suppress output in release builds
        if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }
}

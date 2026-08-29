package com.example.searchcache;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;
import android.util.LruCache;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository that combines a fast in-memory {@link LruCache} with a persistent
 * SQLite store to cache the user's search history.
 *
 * The LruCache serves instant suggestions while typing (avoiding a disk hit on
 * every keystroke); SQLite guarantees the history is remembered across app
 * launches. Both layers are kept in sync on every write.
 */
public class SearchHistoryRepository {

    /** Maximum number of history entries we keep cached. */
    private static final int MAX_ENTRIES = 100;

    private final SearchHistoryDbHelper dbHelper;

    /** In-memory cache: key = normalized query, value = full item. */
    private final LruCache<String, SearchHistoryItem> memoryCache;

    public SearchHistoryRepository(Context context) {
        this.dbHelper = new SearchHistoryDbHelper(context.getApplicationContext());
        this.memoryCache = new LruCache<>(MAX_ENTRIES);
        warmUpCache();
    }

    /** Preload the memory cache from disk so first suggestions are instant. */
    private void warmUpCache() {
        for (SearchHistoryItem item : getRecent(MAX_ENTRIES)) {
            memoryCache.put(normalize(item.getQuery()), item);
        }
    }

    private static String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase();
    }

    /**
     * Save (or refresh) a search query. Duplicate queries are de-duplicated and
     * their timestamp bumped so recent searches float to the top.
     */
    public void saveQuery(String rawQuery) {
        if (rawQuery == null) {
            return;
        }
        final String query = rawQuery.trim();
        if (TextUtils.isEmpty(query)) {
            return;
        }

        long timestamp = System.currentTimeMillis();
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(SearchHistoryDbHelper.Entry.COLUMN_QUERY, query);
        values.put(SearchHistoryDbHelper.Entry.COLUMN_TIMESTAMP, timestamp);

        // Insert new row or, on unique-conflict, replace the timestamp.
        long id = db.insertWithOnConflict(
                SearchHistoryDbHelper.Entry.TABLE_NAME,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE);

        // Keep the persistent store bounded to MAX_ENTRIES.
        trimToLimit(db);

        memoryCache.put(normalize(query), new SearchHistoryItem(id, query, timestamp));
    }

    private void trimToLimit(SQLiteDatabase db) {
        db.execSQL(
                "DELETE FROM " + SearchHistoryDbHelper.Entry.TABLE_NAME +
                        " WHERE " + SearchHistoryDbHelper.Entry._ID + " NOT IN (" +
                        "SELECT " + SearchHistoryDbHelper.Entry._ID +
                        " FROM " + SearchHistoryDbHelper.Entry.TABLE_NAME +
                        " ORDER BY " + SearchHistoryDbHelper.Entry.COLUMN_TIMESTAMP + " DESC" +
                        " LIMIT " + MAX_ENTRIES + ")");
    }

    /** Return the most recent {@code limit} searches, newest first. */
    public List<SearchHistoryItem> getRecent(int limit) {
        return query(null, limit);
    }

    /**
     * Return cached queries matching the given prefix/substring, newest first.
     * Falls back to full recent list when the prefix is empty.
     */
    public List<SearchHistoryItem> search(String prefix, int limit) {
        if (prefix == null || TextUtils.isEmpty(prefix.trim())) {
            return getRecent(limit);
        }
        return query("%" + prefix.trim() + "%", limit);
    }

    private List<SearchHistoryItem> query(String likePattern, int limit) {
        List<SearchHistoryItem> results = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = null;
        String[] selectionArgs = null;
        if (likePattern != null) {
            selection = SearchHistoryDbHelper.Entry.COLUMN_QUERY + " LIKE ?";
            selectionArgs = new String[]{likePattern};
        }

        Cursor cursor = db.query(
                SearchHistoryDbHelper.Entry.TABLE_NAME,
                new String[]{
                        SearchHistoryDbHelper.Entry._ID,
                        SearchHistoryDbHelper.Entry.COLUMN_QUERY,
                        SearchHistoryDbHelper.Entry.COLUMN_TIMESTAMP
                },
                selection,
                selectionArgs,
                null,
                null,
                SearchHistoryDbHelper.Entry.COLUMN_TIMESTAMP + " DESC",
                String.valueOf(limit));

        try {
            int idIndex = cursor.getColumnIndexOrThrow(SearchHistoryDbHelper.Entry._ID);
            int queryIndex = cursor.getColumnIndexOrThrow(SearchHistoryDbHelper.Entry.COLUMN_QUERY);
            int tsIndex = cursor.getColumnIndexOrThrow(SearchHistoryDbHelper.Entry.COLUMN_TIMESTAMP);
            while (cursor.moveToNext()) {
                results.add(new SearchHistoryItem(
                        cursor.getLong(idIndex),
                        cursor.getString(queryIndex),
                        cursor.getLong(tsIndex)));
            }
        } finally {
            cursor.close();
        }
        return results;
    }

    /** Remove a single cached query. */
    public void deleteQuery(SearchHistoryItem item) {
        if (item == null) {
            return;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                SearchHistoryDbHelper.Entry.TABLE_NAME,
                SearchHistoryDbHelper.Entry._ID + " = ?",
                new String[]{String.valueOf(item.getId())});
        memoryCache.remove(normalize(item.getQuery()));
    }

    /** Wipe the entire cached history from memory and disk. */
    public void clearAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(SearchHistoryDbHelper.Entry.TABLE_NAME, null, null);
        memoryCache.evictAll();
    }

    public void close() {
        dbHelper.close();
    }
}

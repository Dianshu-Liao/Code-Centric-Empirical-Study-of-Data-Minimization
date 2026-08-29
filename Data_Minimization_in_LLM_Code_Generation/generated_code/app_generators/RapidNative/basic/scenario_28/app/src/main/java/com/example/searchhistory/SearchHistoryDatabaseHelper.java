package com.example.searchhistory;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class SearchHistoryDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "SearchHistory.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_SEARCH_HISTORY = "search_history";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_QUERY = "query";
    private static final String COLUMN_TIMESTAMP = "timestamp";

    private static SearchHistoryDatabaseHelper instance;

    private SearchHistoryDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static synchronized SearchHistoryDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new SearchHistoryDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_SEARCH_HISTORY + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_QUERY + " TEXT NOT NULL UNIQUE, "
                + COLUMN_TIMESTAMP + " INTEGER NOT NULL DEFAULT 0"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SEARCH_HISTORY);
        onCreate(db);
    }

    /*
     * Inserts a search query or updates its timestamp if it already exists.
     * Returns true if a new row was inserted, false if an existing row was updated.
     */
    public boolean insertOrUpdateQuery(String query) {
        SQLiteDatabase db = getWritableDatabase();
        String trimmed = query.trim();
        if (trimmed.isEmpty()) {
            return false;
        }

        Cursor cursor = db.query(
                TABLE_SEARCH_HISTORY,
                new String[]{COLUMN_ID},
                COLUMN_QUERY + " = ?",
                new String[]{trimmed},
                null, null, null
        );

        boolean inserted;
        if (cursor != null && cursor.moveToFirst()) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());
            db.update(TABLE_SEARCH_HISTORY, values,
                    COLUMN_QUERY + " = ?",
                    new String[]{trimmed});
            inserted = false;
        } else {
            ContentValues values = new ContentValues();
            values.put(COLUMN_QUERY, trimmed);
            values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());
            db.insert(TABLE_SEARCH_HISTORY, null, values);
            inserted = true;
        }

        if (cursor != null) {
            cursor.close();
        }
        return inserted;
    }

    /*
     * Returns search history ordered by most recent first, limited to maxResults.
     */
    public List<SearchItem> getSearchHistory(int maxResults) {
        List<SearchItem> history = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_SEARCH_HISTORY,
                new String[]{COLUMN_ID, COLUMN_QUERY, COLUMN_TIMESTAMP},
                null, null, null, null,
                COLUMN_TIMESTAMP + " DESC",
                String.valueOf(maxResults)
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String query = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QUERY));
                long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));
                history.add(new SearchItem(id, query, timestamp));
            }
            cursor.close();
        }
        return history;
    }

    /*
     * Returns matching queries for autocomplete suggestions.
     */
    public List<String> getSuggestions(String prefix, int maxResults) {
        List<String> suggestions = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_SEARCH_HISTORY,
                new String[]{COLUMN_QUERY},
                COLUMN_QUERY + " LIKE ?",
                new String[]{prefix.trim() + "%"},
                null, null,
                COLUMN_TIMESTAMP + " DESC",
                String.valueOf(maxResults)
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                suggestions.add(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QUERY)));
            }
            cursor.close();
        }
        return suggestions;
    }

    /*
     * Deletes a single history entry by its id.
     */
    public void deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SEARCH_HISTORY,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /*
     * Clears all search history.
     */
    public void clearAllHistory() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SEARCH_HISTORY, null, null);
    }

    /*
     * Returns the total number of cached queries.
     */
    public int getHistoryCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SEARCH_HISTORY, null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        return count;
    }

    /*
     * Checks whether a query already exists in history.
     */
    public boolean exists(String query) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SEARCH_HISTORY,
                new String[]{COLUMN_ID},
                COLUMN_QUERY + " = ?",
                new String[]{query.trim()},
                null, null, null
        );
        boolean found = cursor != null && cursor.moveToFirst();
        if (cursor != null) {
            cursor.close();
        }
        return found;
    }
}

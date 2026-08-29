package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import com.example.BuildConfig;
import com.example.db.BookmarkContract.BookmarkEntry;
import com.example.model.Bookmark;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite Database Helper for Bookmarks.
 * Compliance & Data Minimization Features:
 * 1. Uses SQLiteQueryBuilder with setProjectionMap() and setStrict(true) to enforce column whitelisting.
 * 2. Requires explicit projections and bounds query result sizes using LIMIT.
 * 3. Enforces automated data retention policy (prunes records older than 30 days).
 * 4. Guards log statements using BuildConfig.DEBUG.
 */
public class BookmarkDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "BookmarkDbHelper";
    private static final String DATABASE_NAME = "bookmarks.db";
    private static final int DATABASE_VERSION = 1;

    // Data retention limit: 30 days in milliseconds
    private static final long RETENTION_PERIOD_MS = 30L * 24 * 60 * 60 * 1000;

    public BookmarkDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String SQL_CREATE_BOOKMARKS_TABLE = "CREATE TABLE " + BookmarkEntry.TABLE_NAME + " ("
                + BookmarkEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + BookmarkEntry.COLUMN_TITLE + " TEXT NOT NULL, "
                + BookmarkEntry.COLUMN_URL + " TEXT NOT NULL, "
                + BookmarkEntry.COLUMN_CREATED_AT + " INTEGER NOT NULL);";

        db.execSQL(SQL_CREATE_BOOKMARKS_TABLE);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Bookmarks table created with minimal column schema.");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + BookmarkEntry.TABLE_NAME);
        onCreate(db);
    }

    /**
     * Inserts a bookmark using minimal parameters.
     */
    public long insertBookmark(Bookmark bookmark) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(BookmarkEntry.COLUMN_TITLE, bookmark.getTitle());
        values.put(BookmarkEntry.COLUMN_URL, bookmark.getUrl());
        values.put(BookmarkEntry.COLUMN_CREATED_AT, bookmark.getCreatedAt());

        long newRowId = db.insert(BookmarkEntry.TABLE_NAME, null, values);

        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Inserted bookmark ID: " + newRowId);
        }

        // Perform retention cleanup after insertion
        purgeExpiredBookmarks(db);

        return newRowId;
    }

    /**
     * Queries bookmarks using SQLiteQueryBuilder with setProjectionMap() and setStrict(true).
     * Enforces explicit projections and bounds result size (LIMIT).
     */
    public List<Bookmark> getRecentBookmarks(int limit) {
        List<Bookmark> bookmarks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        // Data Minimization: SQLiteQueryBuilder with strict projection enforcement
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(BookmarkEntry.TABLE_NAME);
        qb.setProjectionMap(BookmarkEntry.PROJECTION_MAP);
        qb.setStrict(true); // Enforces strict projection and prevents column injection

        // Data Minimization: Specify explicit projection array, avoid SELECT *
        String[] projection = BookmarkEntry.MINIMAL_PROJECTION;
        String sortOrder = BookmarkEntry.COLUMN_CREATED_AT + " DESC";
        String limitClause = String.valueOf(Math.min(limit, 50)); // Bounded result set

        try (Cursor cursor = qb.query(
                db,
                projection,
                null,
                null,
                null,
                null,
                sortOrder,
                limitClause)) {

            if (cursor != null && cursor.moveToFirst()) {
                int idIndex = cursor.getColumnIndexOrThrow(BookmarkEntry._ID);
                int titleIndex = cursor.getColumnIndexOrThrow(BookmarkEntry.COLUMN_TITLE);
                int urlIndex = cursor.getColumnIndexOrThrow(BookmarkEntry.COLUMN_URL);
                int createdIndex = cursor.getColumnIndexOrThrow(BookmarkEntry.COLUMN_CREATED_AT);

                do {
                    long id = cursor.getLong(idIndex);
                    String title = cursor.getString(titleIndex);
                    String url = cursor.getString(urlIndex);
                    long createdAt = cursor.getLong(createdIndex);

                    bookmarks.add(new Bookmark(id, title, url, createdAt));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying database with strict projection builder", e);
            }
        }

        return bookmarks;
    }

    /**
     * Data Retention Policy: Prunes bookmarks older than 30 days.
     */
    public void purgeExpiredBookmarks(SQLiteDatabase db) {
        long cutoffTime = System.currentTimeMillis() - RETENTION_PERIOD_MS;
        String whereClause = BookmarkEntry.COLUMN_CREATED_AT + " < ?";
        String[] whereArgs = new String[] { String.valueOf(cutoffTime) };

        int deletedRows = db.delete(BookmarkEntry.TABLE_NAME, whereClause, whereArgs);

        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Purged " + deletedRows + " expired bookmark records.");
        }
    }

    /**
     * Explicit user-triggered session & cache cleanup.
     */
    public void clearAllBookmarks() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(BookmarkEntry.TABLE_NAME, null, null);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "User triggered data wipe: All bookmarks cleared.");
        }
    }
}

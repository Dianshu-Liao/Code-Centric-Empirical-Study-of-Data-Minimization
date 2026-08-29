package com.example.bookmarkapp.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.bookmarkapp.BuildConfig;
import com.example.bookmarkapp.model.Bookmark;

import java.util.ArrayList;
import java.util.List;

public class BookmarkDao {

    private static final String TAG = "BookmarkDao";
    private final SQLiteDatabase database;
    private final BookmarkDbHelper dbHelper;

    public BookmarkDao(Context context) {
        dbHelper = new BookmarkDbHelper(context);
        database = dbHelper.getWritableDatabase();
    }

    public long addBookmark(Bookmark bookmark) {
        ContentValues values = new ContentValues();
        values.put(BookmarkDbHelper.COLUMN_URL, bookmark.getUrl());
        values.put(BookmarkDbHelper.COLUMN_CREATED_AT, bookmark.getCreatedAt());

        // The `nullColumnHack` is null, which is fine when values are not empty.
        return database.insert(BookmarkDbHelper.TABLE_BOOKMARKS, null, values);
    }

    public List<Bookmark> getAllBookmarks() {
        List<Bookmark> bookmarks = new ArrayList<>();

        // DATA MINIMIZATION: Local Data Access
        // - Explicitly define the projection (columns to retrieve). Avoid "SELECT *".
        // - This ensures only the data required by the feature is loaded into memory.
        String[] projection = {
                BookmarkDbHelper.COLUMN_ID,
                BookmarkDbHelper.COLUMN_URL,
                BookmarkDbHelper.COLUMN_CREATED_AT
        };

        // - Apply a sort order to bound the result set in a predictable way.
        String sortOrder = BookmarkDbHelper.COLUMN_CREATED_AT + " DESC";

        Cursor cursor = null;
        try {
            cursor = database.query(
                    BookmarkDbHelper.TABLE_BOOKMARKS,
                    projection,
                    null, // No selection (WHERE clause), retrieve all rows
                    null, // No selection arguments
                    null, // No grouping
                    null, // No filtering by row groups
                    sortOrder
            );

            if (cursor != null && cursor.moveToFirst()) {
                do {
                    long id = cursor.getLong(cursor.getColumnIndexOrThrow(BookmarkDbHelper.COLUMN_ID));
                    String url = cursor.getString(cursor.getColumnIndexOrThrow(BookmarkDbHelper.COLUMN_URL));
                    long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(BookmarkDbHelper.COLUMN_CREATED_AT));
                    bookmarks.add(new Bookmark(id, url, createdAt));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            // DATA MINIMIZATION: Logging
            // Guard logs to prevent leaking information in production builds.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error while trying to get bookmarks from database", e);
            }
            return null; // Indicate failure
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return bookmarks;
    }

    public int deleteBookmark(long bookmarkId) {
        // DATA MINIMIZATION: Local Data Access
        // - Apply a row-level predicate (WHERE clause) to ensure only the specific,
        //   targeted data is affected.
        String selection = BookmarkDbHelper.COLUMN_ID + " = ?";
        String[] selectionArgs = {String.valueOf(bookmarkId)};

        return database.delete(BookmarkDbHelper.TABLE_BOOKMARKS, selection, selectionArgs);
    }
}

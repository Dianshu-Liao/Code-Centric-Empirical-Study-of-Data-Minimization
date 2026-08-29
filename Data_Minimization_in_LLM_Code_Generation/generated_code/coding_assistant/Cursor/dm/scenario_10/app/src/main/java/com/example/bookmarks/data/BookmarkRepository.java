package com.example.bookmarks.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

public class BookmarkRepository {
    private static final long DEFAULT_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L;
    private final Context appContext;

    public BookmarkRepository(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public long saveLocalBookmark(String title, String url) {
        long now = System.currentTimeMillis();
        long expiresAt = now + DEFAULT_RETENTION_MS;
        ContentValues values = new ContentValues();
        values.put(BookmarkContract.BookmarkEntry.COLUMN_TITLE, title);
        values.put(BookmarkContract.BookmarkEntry.COLUMN_URL, url);
        values.put(BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT, now);
        values.put(BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT, expiresAt);

        Uri inserted = appContext.getContentResolver().insert(BookmarkContract.CONTENT_URI, values);
        if (inserted == null) {
            throw new IllegalStateException("Bookmark insert failed");
        }
        return Long.parseLong(inserted.getLastPathSegment());
    }

    public List<Bookmark> loadRecentBookmarks(int maxRows) {
        int bounded = Math.max(1, Math.min(maxRows, 100));
        Uri uri = BookmarkContract.CONTENT_URI.buildUpon()
                .appendQueryParameter("limit", String.valueOf(bounded))
                .build();

        String[] projection = BookmarkContract.BookmarkEntry.MINIMUM_PROJECTION;
        String selection = BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT + " > ?";
        String[] args = new String[]{String.valueOf(System.currentTimeMillis())};

        List<Bookmark> out = new ArrayList<>();
        try (Cursor cursor = appContext.getContentResolver().query(
                uri,
                projection,
                selection,
                args,
                BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT + " DESC"
        )) {
            if (cursor == null) {
                return out;
            }
            int idIx = cursor.getColumnIndexOrThrow(BookmarkContract.BookmarkEntry._ID);
            int titleIx = cursor.getColumnIndexOrThrow(BookmarkContract.BookmarkEntry.COLUMN_TITLE);
            int urlIx = cursor.getColumnIndexOrThrow(BookmarkContract.BookmarkEntry.COLUMN_URL);
            int createdIx = cursor.getColumnIndexOrThrow(BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT);
            int expiresIx = cursor.getColumnIndexOrThrow(BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT);
            while (cursor.moveToNext()) {
                out.add(new Bookmark(
                        cursor.getLong(idIx),
                        cursor.getString(titleIx),
                        cursor.getString(urlIx),
                        cursor.getLong(createdIx),
                        cursor.getLong(expiresIx)
                ));
            }
        }
        return out;
    }

    public int purgeExpired() {
        String where = BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT + " <= ?";
        String[] args = new String[]{String.valueOf(System.currentTimeMillis())};
        return appContext.getContentResolver().delete(BookmarkContract.CONTENT_URI, where, args);
    }
}

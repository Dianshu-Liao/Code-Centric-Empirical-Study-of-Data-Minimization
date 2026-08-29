package com.example.bookmarks.data;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.text.TextUtils;

import java.util.HashMap;
import java.util.Map;

public class BookmarkProvider extends ContentProvider {
    private static final int BOOKMARKS = 1;
    private static final int BOOKMARK_ID = 2;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        URI_MATCHER.addURI(BookmarkContract.AUTHORITY, "bookmarks", BOOKMARKS);
        URI_MATCHER.addURI(BookmarkContract.AUTHORITY, "bookmarks/#", BOOKMARK_ID);

        PROJECTION_MAP.put(BookmarkContract.BookmarkEntry._ID, BookmarkContract.BookmarkEntry._ID);
        PROJECTION_MAP.put(BookmarkContract.BookmarkEntry.COLUMN_TITLE, BookmarkContract.BookmarkEntry.COLUMN_TITLE);
        PROJECTION_MAP.put(BookmarkContract.BookmarkEntry.COLUMN_URL, BookmarkContract.BookmarkEntry.COLUMN_URL);
        PROJECTION_MAP.put(BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT, BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT);
        PROJECTION_MAP.put(BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT, BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT);
    }

    private BookmarkDbHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new BookmarkDbHelper(getContext());
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(BookmarkContract.BookmarkEntry.TABLE);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        String resolvedSelection = selection;
        String[] resolvedArgs = selectionArgs;
        int match = URI_MATCHER.match(uri);
        if (match == BOOKMARK_ID) {
            String id = uri.getLastPathSegment();
            resolvedSelection = appendSelection(selection, BookmarkContract.BookmarkEntry._ID + "=?");
            resolvedArgs = appendArgs(selectionArgs, id);
        } else if (match != BOOKMARKS) {
            throw new IllegalArgumentException("Unknown URI: " + uri);
        }

        String[] safeProjection = projection == null
                ? BookmarkContract.BookmarkEntry.MINIMUM_PROJECTION
                : projection;

        String order = TextUtils.isEmpty(sortOrder)
                ? BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT + " DESC"
                : sortOrder;

        String limit = sanitizeLimit(uri.getQueryParameter("limit"));
        return builder.query(db, safeProjection, resolvedSelection, resolvedArgs, null, null, order, limit);
    }

    @Override
    public String getType(Uri uri) {
        int match = URI_MATCHER.match(uri);
        if (match == BOOKMARKS) {
            return "vnd.android.cursor.dir/vnd." + BookmarkContract.AUTHORITY + ".bookmarks";
        }
        if (match == BOOKMARK_ID) {
            return "vnd.android.cursor.item/vnd." + BookmarkContract.AUTHORITY + ".bookmarks";
        }
        throw new IllegalArgumentException("Unknown URI: " + uri);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        if (URI_MATCHER.match(uri) != BOOKMARKS) {
            throw new IllegalArgumentException("Unknown URI for insert: " + uri);
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insertOrThrow(BookmarkContract.BookmarkEntry.TABLE, null, values);
        return ContentUris.withAppendedId(BookmarkContract.CONTENT_URI, id);
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int match = URI_MATCHER.match(uri);
        if (match == BOOKMARK_ID) {
            String id = uri.getLastPathSegment();
            String where = appendSelection(selection, BookmarkContract.BookmarkEntry._ID + "=?");
            String[] args = appendArgs(selectionArgs, id);
            return db.delete(BookmarkContract.BookmarkEntry.TABLE, where, args);
        } else if (match == BOOKMARKS) {
            return db.delete(BookmarkContract.BookmarkEntry.TABLE, selection, selectionArgs);
        }
        throw new IllegalArgumentException("Unknown URI for delete: " + uri);
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int match = URI_MATCHER.match(uri);
        if (match == BOOKMARK_ID) {
            String id = uri.getLastPathSegment();
            String where = appendSelection(selection, BookmarkContract.BookmarkEntry._ID + "=?");
            String[] args = appendArgs(selectionArgs, id);
            return db.update(BookmarkContract.BookmarkEntry.TABLE, values, where, args);
        } else if (match == BOOKMARKS) {
            return db.update(BookmarkContract.BookmarkEntry.TABLE, values, selection, selectionArgs);
        }
        throw new IllegalArgumentException("Unknown URI for update: " + uri);
    }

    private static String appendSelection(String base, String append) {
        if (TextUtils.isEmpty(base)) {
            return append;
        }
        return "(" + base + ") AND (" + append + ")";
    }

    private static String[] appendArgs(String[] base, String value) {
        if (base == null || base.length == 0) {
            return new String[]{value};
        }
        String[] result = new String[base.length + 1];
        System.arraycopy(base, 0, result, 0, base.length);
        result[base.length] = value;
        return result;
    }

    private static String sanitizeLimit(String candidate) {
        if (candidate == null) {
            return "100";
        }
        try {
            int n = Integer.parseInt(candidate);
            if (n <= 0) {
                return "100";
            }
            return String.valueOf(Math.min(n, 100));
        } catch (NumberFormatException ex) {
            return "100";
        }
    }
}

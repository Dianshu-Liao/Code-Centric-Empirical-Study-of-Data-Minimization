package com.example.bookmarks.data;

import android.net.Uri;
import android.provider.BaseColumns;

public final class BookmarkContract {
    private BookmarkContract() {}

    public static final String AUTHORITY = "com.example.bookmarks.provider.bookmarks";
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/bookmarks");

    public static final class BookmarkEntry implements BaseColumns {
        public static final String TABLE = "bookmarks";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_URL = "url";
        public static final String COLUMN_CREATED_AT = "created_at";
        public static final String COLUMN_EXPIRES_AT = "expires_at";

        public static final String[] MINIMUM_PROJECTION = new String[]{
                _ID, COLUMN_TITLE, COLUMN_URL, COLUMN_CREATED_AT, COLUMN_EXPIRES_AT
        };
    }
}

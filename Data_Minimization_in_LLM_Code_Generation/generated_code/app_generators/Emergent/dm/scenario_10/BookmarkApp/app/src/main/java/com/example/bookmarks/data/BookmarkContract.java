package com.example.bookmarks.data;

import android.provider.BaseColumns;

/** Explicit schema; no SELECT * anywhere in the app. */
public final class BookmarkContract {

    private BookmarkContract() {
    }

    public static final class Entry implements BaseColumns {
        public static final String TABLE = "bookmarks";
        public static final String COL_SERVER_ID = "server_id";
        public static final String COL_TITLE = "title_enc";   // encrypted at rest
        public static final String COL_URL = "url_enc";        // encrypted at rest
        public static final String COL_NOTE = "note_enc";      // encrypted at rest
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }
}

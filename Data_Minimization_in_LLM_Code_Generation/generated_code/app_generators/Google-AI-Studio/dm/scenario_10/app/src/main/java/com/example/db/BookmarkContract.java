package com.example.db;

import android.provider.BaseColumns;
import java.util.HashMap;
import java.util.Map;

/**
 * Database Contract for Bookmarks.
 * Data Minimization Compliance: Explicitly defines required column names and maintains a projection map
 * for SQLiteQueryBuilder column whitelisting.
 */
public final class BookmarkContract {

    private BookmarkContract() {}

    public static class BookmarkEntry implements BaseColumns {
        public static final String TABLE_NAME = "bookmarks";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_URL = "url";
        public static final String COLUMN_CREATED_AT = "created_at";

        // Whitelisted Projection Map for SQLiteQueryBuilder strict projection enforcement
        public static final Map<String, String> PROJECTION_MAP = new HashMap<>();

        static {
            PROJECTION_MAP.put(_ID, _ID);
            PROJECTION_MAP.put(COLUMN_TITLE, COLUMN_TITLE);
            PROJECTION_MAP.put(COLUMN_URL, COLUMN_URL);
            PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
        }

        // Minimal explicit column array to avoid SELECT * queries
        public static final String[] MINIMAL_PROJECTION = new String[] {
            _ID,
            COLUMN_TITLE,
            COLUMN_URL,
            COLUMN_CREATED_AT
        };
    }
}

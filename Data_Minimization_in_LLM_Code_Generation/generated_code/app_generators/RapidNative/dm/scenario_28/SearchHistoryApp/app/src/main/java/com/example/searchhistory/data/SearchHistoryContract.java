package com.example.searchhistory.data;

import android.content.ContentValues;
import android.provider.BaseColumns;

/**
 * Contract class defining the search history database schema.
 *
 * Data Minimization:
 * - Explicitly defines required columns only; no wildcard schema.
 * - Each column has a documented purpose and retention justification.
 * - expires_at column enforces time-based data expiry (7-day retention).
 */
public final class SearchHistoryContract {

    // Prevent instantiation
    private SearchHistoryContract() {}

    /**
     * Search history table schema.
     * Only stores: query string, timestamp, and expiry.
     * No user identifiers, device identifiers, or PII are stored.
     */
    public static final class SearchHistoryEntry implements BaseColumns {
        public static final String TABLE_NAME = "search_history";

        /** Unique row identifier (auto-increment). */
        public static final String _ID = BaseColumns._ID;

        /**
         * The search query text entered by the user.
         * TYPE: TEXT NOT NULL
         * Retention: deleted after expires_at or on user-initiated clear.
         */
        public static final String COLUMN_QUERY = "query";

        /**
         * Unix timestamp (millis) when the search was performed.
         * TYPE: INTEGER NOT NULL
         * Purpose: ordering, retention policy enforcement.
         */
        public static final String COLUMN_TIMESTAMP = "timestamp";

        /**
         * Unix timestamp (millis) when this entry should be automatically deleted.
         * TYPE: INTEGER NOT NULL
         * Default: timestamp + 7 days (604800000 ms)
         * Enforces systematic retention policy at the schema level.
         */
        public static final String COLUMN_EXPIRES_AT = "expires_at";

        // --- Explicit column projection map keys ---
        // Used with SQLiteQueryBuilder.setProjectionMap() for column whitelisting.

        public static final String[] MINIMAL_PROJECTION = {
                _ID,
                COLUMN_QUERY,
                COLUMN_TIMESTAMP
        };

        public static final String[] FULL_PROJECTION = {
                _ID,
                COLUMN_QUERY,
                COLUMN_TIMESTAMP,
                COLUMN_EXPIRES_AT
        };

        /** 7 days in milliseconds */
        public static final long DEFAULT_RETENTION_MS = 7 * 24 * 60 * 60 * 1000L;

        /** Maximum number of history entries retained (FIFO eviction). */
        public static final int MAX_HISTORY_ENTRIES = 100;

        /**
         * Creates a ContentValues with only the explicitly required columns.
         * No extraneous or PII-laden fields are bundled.
         */
        public static ContentValues buildContentValues(String query, long timestamp) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_QUERY, sanitizeQuery(query));
            values.put(COLUMN_TIMESTAMP, timestamp);
            values.put(COLUMN_EXPIRES_AT, timestamp + DEFAULT_RETENTION_MS);
            return values;
        }

        /**
         * Sanitize query: trim whitespace, truncate to 500 chars max.
         * Prevents storing excessively long strings that could contain
         * accidentally pasted sensitive data.
         */
        private static String sanitizeQuery(String query) {
            if (query == null) return "";
            String trimmed = query.trim();
            if (trimmed.length() > 500) {
                trimmed = trimmed.substring(0, 500);
            }
            return trimmed;
        }
    }
}

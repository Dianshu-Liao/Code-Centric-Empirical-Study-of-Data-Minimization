package com.example.searchcache.data;

import android.provider.BaseColumns;

/**
 * Schema definition for the local search-history cache.
 *
 * Search terms are never stored as plaintext: only the AES-GCM ciphertext and
 * its per-row IV are persisted. A creation timestamp supports the time-based
 * retention policy (see RetentionManager).
 */
public final class SearchHistoryContract {

    private SearchHistoryContract() {
    }

    public static final class SearchEntry implements BaseColumns {
        public static final String TABLE_NAME = "search_history";

        /** AES-GCM ciphertext of the search term (BLOB). */
        public static final String COLUMN_TERM_CIPHERTEXT = "term_ciphertext";
        /** IV/nonce used for the ciphertext (BLOB). */
        public static final String COLUMN_TERM_IV = "term_iv";
        /** Epoch millis when the entry was created (used for expiry). */
        public static final String COLUMN_CREATED_AT = "created_at";

        public static final String SQL_CREATE_TABLE =
                "CREATE TABLE " + TABLE_NAME + " (" +
                        _ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                        COLUMN_TERM_CIPHERTEXT + " BLOB NOT NULL," +
                        COLUMN_TERM_IV + " BLOB NOT NULL," +
                        COLUMN_CREATED_AT + " INTEGER NOT NULL)";

        public static final String SQL_DROP_TABLE =
                "DROP TABLE IF EXISTS " + TABLE_NAME;
    }
}

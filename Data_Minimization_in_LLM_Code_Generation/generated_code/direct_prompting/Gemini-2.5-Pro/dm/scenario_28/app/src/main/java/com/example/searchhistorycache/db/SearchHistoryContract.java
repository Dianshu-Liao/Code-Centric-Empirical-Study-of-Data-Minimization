package com.example.searchhistorycache.db;

import android.provider.BaseColumns;

/**
 * Defines the schema for the search history database.
 * This contract class prevents hardcoding table and column names throughout the app.
 */
public final class SearchHistoryContract {

    // To prevent someone from accidentally instantiating the contract class,
    // make the constructor private.
    private SearchHistoryContract() {}

    /* Inner class that defines the table contents */
    public static class HistoryEntry implements BaseColumns {
        public static final String TABLE_NAME = "history";
        public static final String COLUMN_NAME_QUERY = "query";
    }
}

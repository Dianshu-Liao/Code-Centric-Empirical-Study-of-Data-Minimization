package com.example.searchhistorycache;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class SearchHistoryDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "search_history.db";
    private static final int DB_VERSION = 1;

    SearchHistoryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + SearchHistoryContract.History.TABLE + " (" +
                        SearchHistoryContract.History._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        SearchHistoryContract.History.COL_QUERY + " TEXT NOT NULL, " +
                        SearchHistoryContract.History.COL_LAST_USED_AT + " INTEGER NOT NULL" +
                        ")"
        );

        // Minimize duplicates and storage: unique query.
        db.execSQL(
                "CREATE UNIQUE INDEX idx_history_query_unique ON " +
                        SearchHistoryContract.History.TABLE + " (" +
                        SearchHistoryContract.History.COL_QUERY +
                        ")"
        );

        // Efficient recency queries and cleanup.
        db.execSQL(
                "CREATE INDEX idx_history_last_used ON " +
                        SearchHistoryContract.History.TABLE + " (" +
                        SearchHistoryContract.History.COL_LAST_USED_AT +
                        ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No-op for v1.
    }
}

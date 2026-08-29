package com.example.searchcache.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.searchcache.data.SearchHistoryContract.SearchEntry;

/**
 * SQLiteOpenHelper for the encrypted search-history cache database.
 */
public final class SearchHistoryDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "search_history.db";
    private static final int DATABASE_VERSION = 1;

    public SearchHistoryDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SearchEntry.SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Cache data is reconstructible; a destructive upgrade is acceptable and
        // avoids retaining stale/legacy rows beyond their intended lifetime.
        db.execSQL(SearchEntry.SQL_DROP_TABLE);
        onCreate(db);
    }
}

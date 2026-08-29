package com.example.scenario27.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SearchHistoryDatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "search_history.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_HISTORY = "search_history";
    public static final String COL_ID = "_id";
    public static final String COL_QUERY_IV = "query_iv";
    public static final String COL_QUERY_CIPHER = "query_cipher";
    public static final String COL_SEARCHED_AT = "searched_at";
    public static final String COL_EXPIRES_AT = "expires_at";

    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_HISTORY + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_QUERY_IV + " TEXT NOT NULL, " +
                    COL_QUERY_CIPHER + " TEXT NOT NULL, " +
                    COL_SEARCHED_AT + " INTEGER NOT NULL, " +
                    COL_EXPIRES_AT + " INTEGER NOT NULL)";

    private static final String SQL_CREATE_INDEX =
            "CREATE INDEX idx_search_history_expiry ON " + TABLE_HISTORY + "(" + COL_EXPIRES_AT + ")";

    public SearchHistoryDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
        db.execSQL(SQL_CREATE_INDEX);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HISTORY);
        onCreate(db);
    }
}

package com.example.bookmarks.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class BookmarkDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "bookmarks.db";
    private static final int DB_VERSION = 1;

    public BookmarkDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + BookmarkContract.BookmarkEntry.TABLE + " (" +
                BookmarkContract.BookmarkEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                BookmarkContract.BookmarkEntry.COLUMN_TITLE + " TEXT NOT NULL, " +
                BookmarkContract.BookmarkEntry.COLUMN_URL + " TEXT NOT NULL, " +
                BookmarkContract.BookmarkEntry.COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                BookmarkContract.BookmarkEntry.COLUMN_EXPIRES_AT + " INTEGER NOT NULL" +
                ");";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + BookmarkContract.BookmarkEntry.TABLE);
        onCreate(db);
    }
}

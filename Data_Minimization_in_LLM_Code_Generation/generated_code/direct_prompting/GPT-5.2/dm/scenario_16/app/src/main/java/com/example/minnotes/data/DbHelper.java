package com.example.minnotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + DbContract.Notes.TABLE + " (" +
                        DbContract.Notes._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Notes.COL_TITLE + " TEXT NOT NULL, " +
                        DbContract.Notes.COL_BODY + " TEXT NOT NULL, " +
                        DbContract.Notes.COL_UPDATED_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL("CREATE INDEX idx_notes_updated ON " + DbContract.Notes.TABLE +
                " (" + DbContract.Notes.COL_UPDATED_AT + " DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 only
    }
}

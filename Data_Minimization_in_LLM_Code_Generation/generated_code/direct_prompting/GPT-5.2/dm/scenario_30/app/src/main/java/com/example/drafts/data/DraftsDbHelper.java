package com.example.drafts.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public final class DraftsDbHelper extends SQLiteOpenHelper {

    public DraftsDbHelper(Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + DbContract.Drafts.TABLE + " (" +
                        DbContract.Drafts._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Drafts.COL_MESSAGE + " TEXT NOT NULL, " +
                        DbContract.Drafts.COL_CREATED_AT + " INTEGER NOT NULL, " +
                        DbContract.Drafts.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL("CREATE INDEX idx_drafts_expires ON " + DbContract.Drafts.TABLE +
                " (" + DbContract.Drafts.COL_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 only
    }
}

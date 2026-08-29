package com.example.scenario16notes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class NotesDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    public NotesDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + NotesContract.NotesTable.TABLE_NAME + " ("
                + NotesContract.NotesTable._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + NotesContract.NotesTable.COLUMN_TITLE + " TEXT NOT NULL, "
                + NotesContract.NotesTable.COLUMN_CONTENT_CIPHER + " BLOB NOT NULL, "
                + NotesContract.NotesTable.COLUMN_CONTENT_IV + " BLOB NOT NULL, "
                + NotesContract.NotesTable.COLUMN_UPDATED_AT + " INTEGER NOT NULL, "
                + NotesContract.NotesTable.COLUMN_EXPIRES_AT + " INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX idx_notes_updated_at ON "
                + NotesContract.NotesTable.TABLE_NAME + "("
                + NotesContract.NotesTable.COLUMN_UPDATED_AT + ")");
        db.execSQL("CREATE INDEX idx_notes_expires_at ON "
                + NotesContract.NotesTable.TABLE_NAME + "("
                + NotesContract.NotesTable.COLUMN_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + NotesContract.NotesTable.TABLE_NAME);
        onCreate(db);
    }
}

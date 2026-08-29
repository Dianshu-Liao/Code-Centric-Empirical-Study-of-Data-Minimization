package com.example.securenotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for encrypted notes. Only ciphertext + IV are persisted; the
 * plain text never touches the database.
 */
public final class NotesDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "secure_notes.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_NOTES = "notes";
    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";
    public static final String COL_CIPHERTEXT = "ciphertext";
    public static final String COL_IV = "iv";
    public static final String COL_UPDATED_AT = "updated_at";

    public NotesDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_NOTES + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITLE + " TEXT NOT NULL, " +
                COL_CIPHERTEXT + " TEXT NOT NULL, " +
                COL_IV + " TEXT NOT NULL, " +
                COL_UPDATED_AT + " INTEGER NOT NULL" +
                ");";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }
}

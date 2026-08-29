package com.example.securenotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Creates the app-local SQLite store. All note text columns hold ciphertext. */
public final class NotesDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    public NotesDbHelper(Context context) {
        // App-internal storage only; never on external/shared storage.
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + NotesContract.TABLE + " ("
                + NotesContract.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + NotesContract.COL_TITLE + " TEXT NOT NULL, "
                + NotesContract.COL_BODY + " TEXT NOT NULL, "
                + NotesContract.COL_CREATED_AT + " INTEGER NOT NULL, "
                + NotesContract.COL_UPDATED_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Single-version schema; no migrations yet.
    }
}

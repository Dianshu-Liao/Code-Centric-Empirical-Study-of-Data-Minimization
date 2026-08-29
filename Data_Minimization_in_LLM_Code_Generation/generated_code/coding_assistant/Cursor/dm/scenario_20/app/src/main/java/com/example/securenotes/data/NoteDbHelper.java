package com.example.securenotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class NoteDbHelper extends SQLiteOpenHelper {
    static final String DATABASE_NAME = "secure_notes.db";
    static final int DATABASE_VERSION = 1;

    static final class NotesTable {
        static final String TABLE = "notes";
        static final String COL_ID = "_id";
        static final String COL_IV = "iv";
        static final String COL_CIPHERTEXT = "ciphertext";
        static final String COL_CREATED_AT = "created_at_epoch_ms";
        static final String COL_EXPIRES_AT = "expires_at_epoch_ms";
    }

    public NoteDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + NotesTable.TABLE + " (" +
                        NotesTable.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        NotesTable.COL_IV + " BLOB NOT NULL, " +
                        NotesTable.COL_CIPHERTEXT + " BLOB NOT NULL, " +
                        NotesTable.COL_CREATED_AT + " INTEGER NOT NULL, " +
                        NotesTable.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL(
                "CREATE INDEX idx_notes_expires_at ON " + NotesTable.TABLE +
                        "(" + NotesTable.COL_EXPIRES_AT + ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + NotesTable.TABLE);
        onCreate(db);
    }
}

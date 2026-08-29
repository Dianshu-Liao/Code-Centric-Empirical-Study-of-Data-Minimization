package com.notesapp.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.notesapp.model.NotesContract;
import com.notesapp.model.NotesContract.NoteEntry;

/**
 * SQLiteOpenHelper for the notes database.
 * Creates only the strictly required columns — minimal schema.
 */
public final class NotesDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "NotesDatabaseHelper";

    private static final String SQL_CREATE_NOTES =
        "CREATE TABLE " + NoteEntry.TABLE_NAME + " (" +
            NoteEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
            NoteEntry.COLUMN_TITLE + " TEXT NOT NULL," +
            NoteEntry.COLUMN_CONTENT + " TEXT NOT NULL DEFAULT ''," +
            NoteEntry.COLUMN_CREATED_AT + " INTEGER NOT NULL," +
            NoteEntry.COLUMN_UPDATED_AT + " INTEGER NOT NULL" +
        ")";

    private static final String SQL_CREATE_INDEX_UPDATED =
        "CREATE INDEX idx_notes_updated_at ON " +
            NoteEntry.TABLE_NAME + "(" + NoteEntry.COLUMN_UPDATED_AT + ")";

    private static volatile NotesDatabaseHelper instance;

    private NotesDatabaseHelper(Context context) {
        super(context.getApplicationContext(),
              NotesContract.DATABASE_NAME,
              null,
              NotesContract.DATABASE_VERSION);
    }

    public static NotesDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (NotesDatabaseHelper.class) {
                if (instance == null) {
                    instance = new NotesDatabaseHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_NOTES);
        db.execSQL(SQL_CREATE_INDEX_UPDATED);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future migration handling goes here.
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "onUpgrade from " + oldVersion + " to " + newVersion);
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enforce foreign keys (future-proofing for related tables)
        db.setForeignKeyConstraintsEnabled(true);
    }
}

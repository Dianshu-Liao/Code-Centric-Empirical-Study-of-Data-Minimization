package com.example.draftmessages.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.draftmessages.data.DraftContract.DraftEntry;

/**
 * SQLite helper for the local, app-private drafts database.
 * The database file lives in internal storage and is excluded from backups
 * (see res/xml/backup_rules.xml).
 */
public final class DraftDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "drafts.db";
    private static final int DATABASE_VERSION = 1;

    private static final String SQL_CREATE_DRAFTS =
            "CREATE TABLE " + DraftEntry.TABLE_NAME + " (" +
                    DraftEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    DraftEntry.COLUMN_CONTENT + " BLOB NOT NULL, " +
                    DraftEntry.COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                    DraftEntry.COLUMN_UPDATED_AT + " INTEGER NOT NULL)";

    public DraftDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_DRAFTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Simple strategy for this lightweight app.
        db.execSQL("DROP TABLE IF EXISTS " + DraftEntry.TABLE_NAME);
        onCreate(db);
    }
}

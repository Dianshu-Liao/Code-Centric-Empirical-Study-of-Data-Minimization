package com.example.draftsapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.draftsapp.DraftMessage.Contract;

/**
 * Lightweight SQLite helper for the drafts database.
 *
 * - Creates the table with only the columns the feature requires.
 * - On every open, purges rows past their {@code expires_at} to
 *   enforce a time-based retention policy.
 * - Never logs raw user input (recipient / subject / body).
 */
public final class DraftDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "DraftDbHelper";

    private static final String DB_NAME    = "drafts.db";
    private static final int    DB_VERSION = 1;

    // ---- DDL ---------------------------------------------------------
    private static final String SQL_CREATE =
        "CREATE TABLE " + Contract.TABLE_NAME + " ("
            + Contract.COLUMN_ID         + " TEXT PRIMARY KEY,"
            + Contract.COLUMN_RECIPIENT  + " TEXT NOT NULL,"
            + Contract.COLUMN_SUBJECT    + " TEXT NOT NULL,"
            + Contract.COLUMN_BODY       + " TEXT NOT NULL,"
            + Contract.COLUMN_CREATED_AT + " INTEGER NOT NULL,"
            + Contract.COLUMN_EXPIRES_AT + " INTEGER NOT NULL"
            + ")";

    // Expired-row cleanup — parameterised to avoid injection
    private static final String SQL_PURGE_EXPIRED =
        "DELETE FROM " + Contract.TABLE_NAME
            + " WHERE " + Contract.COLUMN_EXPIRES_AT + " < ?";

    public DraftDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 → future: add migration logic here.
    }

    /**
     * Called every time the database is opened.
     * Purges expired drafts to enforce the retention policy.
     */
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        int deleted = db.delete(Contract.TABLE_NAME,
            Contract.COLUMN_EXPIRES_AT + " < ?",
            new String[]{ String.valueOf(System.currentTimeMillis()) });

        if (BuildConfig.DEBUG && deleted > 0) {
            Log.i(TAG, "Purged " + deleted + " expired draft(s) on open");
        }
    }

    /**
     * Purges ALL drafts — called on account-deletion / credential-reset
     * flows.  Never logs body content.
     */
    public void purgeAll(SQLiteDatabase db) {
        int count = db.delete(Contract.TABLE_NAME, null, null);
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "Purged all drafts — count: " + count);
        }
    }
}

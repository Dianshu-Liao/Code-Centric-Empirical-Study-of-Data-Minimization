package com.example.sessionguard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for the encrypted session store.
 *
 * The table stores only what the session feature needs: the username (for continuity),
 * the AES-GCM IV, the ciphertext of the session token, and an absolute expiry timestamp.
 * No plaintext secret is ever persisted.
 */
public final class SessionDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "session.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "session";
    public static final String COL_ID = "_id";
    public static final String COL_USERNAME = "username";
    public static final String COL_IV = "iv";
    public static final String COL_CIPHERTEXT = "ciphertext";
    public static final String COL_EXPIRES_AT = "expires_at";

    public SessionDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USERNAME + " TEXT NOT NULL, "
                + COL_IV + " BLOB NOT NULL, "
                + COL_CIPHERTEXT + " BLOB NOT NULL, "
                + COL_EXPIRES_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}

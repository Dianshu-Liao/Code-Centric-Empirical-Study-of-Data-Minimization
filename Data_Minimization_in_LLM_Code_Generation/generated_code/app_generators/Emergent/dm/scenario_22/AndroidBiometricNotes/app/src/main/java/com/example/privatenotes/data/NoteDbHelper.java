package com.example.privatenotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for encrypted notes plus the wrapped-DEK metadata row.
 *
 * Note content is stored ONLY as AES-256-GCM ciphertext + IV (never plaintext),
 * satisfying "encrypt sensitive data at rest, including local databases".
 */
public final class NoteDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_NOTES = "notes";
    public static final String COL_ID = "_id";
    public static final String COL_TITLE_IV = "title_iv";
    public static final String COL_TITLE_CT = "title_ct";
    public static final String COL_BODY_IV = "body_iv";
    public static final String COL_BODY_CT = "body_ct";
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_UPDATED_AT = "updated_at";
    public static final String COL_EXPIRES_AT = "expires_at";

    public static final String TABLE_META = "vault_meta";
    public static final String COL_META_ID = "_id";
    public static final String COL_DEK_IV = "dek_iv";
    public static final String COL_DEK_WRAPPED = "dek_wrapped";

    public NoteDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE_NOTES + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_TITLE_IV + " BLOB NOT NULL, " +
                        COL_TITLE_CT + " BLOB NOT NULL, " +
                        COL_BODY_IV + " BLOB NOT NULL, " +
                        COL_BODY_CT + " BLOB NOT NULL, " +
                        COL_CREATED_AT + " INTEGER NOT NULL, " +
                        COL_UPDATED_AT + " INTEGER NOT NULL, " +
                        COL_EXPIRES_AT + " INTEGER NOT NULL)");

        db.execSQL(
                "CREATE TABLE " + TABLE_META + " (" +
                        COL_META_ID + " INTEGER PRIMARY KEY, " +
                        COL_DEK_IV + " BLOB NOT NULL, " +
                        COL_DEK_WRAPPED + " BLOB NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Single-version schema; nothing to migrate yet.
    }
}

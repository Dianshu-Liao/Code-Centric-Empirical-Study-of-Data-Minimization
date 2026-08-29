package com.example.diary.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

/**
 * SQLiteOpenHelper for the app-private diary database.
 *
 * The database file lives in internal, app-private storage. All diary text is
 * encrypted at rest (AES-256-GCM) before it reaches this table, so no plaintext
 * user content is written to disk.
 */
public final class DiaryDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "diary.db";
    private static final int DATABASE_VERSION = 1;

    private static final String SQL_CREATE_ENTRIES =
            "CREATE TABLE " + DiaryContract.Entry.TABLE_NAME + " (" +
                    DiaryContract.Entry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                    DiaryContract.Entry.COLUMN_CIPHERTEXT + " TEXT NOT NULL," +
                    DiaryContract.Entry.COLUMN_IV + " TEXT NOT NULL," +
                    DiaryContract.Entry.COLUMN_MOOD + " TEXT NOT NULL DEFAULT 'none'," +
                    DiaryContract.Entry.COLUMN_CREATED_AT + " INTEGER NOT NULL," +
                    DiaryContract.Entry.COLUMN_UPDATED_AT + " INTEGER NOT NULL)";

    public DiaryDbHelper(@NonNull Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ENTRIES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Single-version schema; nothing to migrate yet.
    }
}

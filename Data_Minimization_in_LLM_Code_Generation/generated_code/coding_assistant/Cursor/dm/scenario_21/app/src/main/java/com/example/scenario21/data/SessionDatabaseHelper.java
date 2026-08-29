package com.example.scenario21.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public final class SessionDatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "session_store.db";
    private static final int DATABASE_VERSION = 1;

    public SessionDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + SessionContract.SessionEntry.TABLE_NAME + " ("
                + SessionContract.SessionEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + SessionContract.SessionEntry.COLUMN_USERNAME + " TEXT NOT NULL, "
                + SessionContract.SessionEntry.COLUMN_ISSUED_AT + " INTEGER NOT NULL, "
                + SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX idx_sessions_expires_at ON "
                + SessionContract.SessionEntry.TABLE_NAME + "("
                + SessionContract.SessionEntry.COLUMN_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + SessionContract.SessionEntry.TABLE_NAME);
        onCreate(db);
    }

    public long replaceSessionMetadata(String username, long issuedAt, long expiresAt) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(SessionContract.SessionEntry.TABLE_NAME, null, null);
            ContentValues values = new ContentValues();
            values.put(SessionContract.SessionEntry.COLUMN_USERNAME, username);
            values.put(SessionContract.SessionEntry.COLUMN_ISSUED_AT, issuedAt);
            values.put(SessionContract.SessionEntry.COLUMN_EXPIRES_AT, expiresAt);
            long id = db.insertOrThrow(SessionContract.SessionEntry.TABLE_NAME, null, values);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public SessionRecord getActiveSessionMetadata(long now) {
        SQLiteDatabase db = getReadableDatabase();
        String[] projection = {
                SessionContract.SessionEntry._ID,
                SessionContract.SessionEntry.COLUMN_USERNAME,
                SessionContract.SessionEntry.COLUMN_ISSUED_AT,
                SessionContract.SessionEntry.COLUMN_EXPIRES_AT
        };
        String selection = SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " > ?";
        String[] args = {String.valueOf(now)};
        Cursor cursor = db.query(
                SessionContract.SessionEntry.TABLE_NAME,
                projection,
                selection,
                args,
                null,
                null,
                SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " DESC",
                "1"
        );
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(SessionContract.SessionEntry._ID));
            String username = cursor.getString(cursor.getColumnIndexOrThrow(SessionContract.SessionEntry.COLUMN_USERNAME));
            long issuedAt = cursor.getLong(cursor.getColumnIndexOrThrow(SessionContract.SessionEntry.COLUMN_ISSUED_AT));
            long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(SessionContract.SessionEntry.COLUMN_EXPIRES_AT));
            return new SessionRecord(id, username, null, issuedAt, expiresAt);
        } finally {
            cursor.close();
        }
    }

    public int deleteExpired(long now) {
        return getWritableDatabase().delete(
                SessionContract.SessionEntry.TABLE_NAME,
                SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(now)}
        );
    }

    public int deleteAll() {
        return getWritableDatabase().delete(SessionContract.SessionEntry.TABLE_NAME, null, null);
    }
}

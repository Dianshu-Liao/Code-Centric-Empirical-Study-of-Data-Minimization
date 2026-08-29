package com.securelogin.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * Local database with strict column whitelisting and time-based record expiry.
 * Only stores non-sensitive user profile metadata — never credentials or tokens.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "user_cache.db";
    private static final int DB_VERSION = 1;

    // Table: user_profile — minimal columns, no PII beyond what's strictly needed
    static final String TABLE_PROFILE = "user_profile";
    static final String COL_ID = "_id";
    static final String COL_EMAIL = "email";
    static final String COL_DISPLAY_NAME = "display_name";
    static final String COL_LAST_LOGIN_MS = "last_login_ms";
    static final String COL_CREATED_MS = "created_ms";

    // Whitelist: maps public column aliases to actual table columns
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COL_ID, TABLE_PROFILE + "." + COL_ID);
        PROJECTION_MAP.put(COL_EMAIL, TABLE_PROFILE + "." + COL_EMAIL);
        PROJECTION_MAP.put(COL_DISPLAY_NAME, TABLE_PROFILE + "." + COL_DISPLAY_NAME);
        PROJECTION_MAP.put(COL_LAST_LOGIN_MS, TABLE_PROFILE + "." + COL_LAST_LOGIN_MS);
        PROJECTION_MAP.put(COL_CREATED_MS, TABLE_PROFILE + "." + COL_CREATED_MS);
    }

    // Records older than 90 days are purged
    private static final long MAX_RECORD_AGE_MS = 90L * 24 * 60 * 60 * 1000;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PROFILE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_DISPLAY_NAME + " TEXT NOT NULL, "
                + COL_LAST_LOGIN_MS + " INTEGER NOT NULL, "
                + COL_CREATED_MS + " INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PROFILE);
        onCreate(db);
    }

    /**
     * Inserts or updates a user profile record. No credential storage.
     */
    public void upsertProfile(String email, String displayName) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COL_EMAIL, email);
            values.put(COL_DISPLAY_NAME, displayName);
            values.put(COL_LAST_LOGIN_MS, System.currentTimeMillis());

            int updated = db.update(TABLE_PROFILE, values,
                    COL_EMAIL + " = ?", new String[]{email});
            if (updated == 0) {
                values.put(COL_CREATED_MS, System.currentTimeMillis());
                db.insertOrThrow(TABLE_PROFILE, null, values);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Queries a user profile by email with explicit projection and strict mode.
     */
    public Cursor getProfileByEmail(String email) {
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_PROFILE);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        // Explicit projection — only the columns we need
        String[] projection = {COL_DISPLAY_NAME, COL_LAST_LOGIN_MS, COL_CREATED_MS};
        String selection = COL_EMAIL + " = ?";
        String[] selectionArgs = {email};

        return qb.query(db, projection, selection, selectionArgs,
                null, null, COL_LAST_LOGIN_MS + " DESC", "1");
    }

    /**
     * Purges expired records beyond the retention window.
     */
    public void purgeExpiredRecords() {
        SQLiteDatabase db = getWritableDatabase();
        long cutoff = System.currentTimeMillis() - MAX_RECORD_AGE_MS;
        db.delete(TABLE_PROFILE,
                COL_LAST_LOGIN_MS + " < ? AND " + COL_CREATED_MS + " < ?",
                new String[]{String.valueOf(cutoff), String.valueOf(cutoff)});
    }
}

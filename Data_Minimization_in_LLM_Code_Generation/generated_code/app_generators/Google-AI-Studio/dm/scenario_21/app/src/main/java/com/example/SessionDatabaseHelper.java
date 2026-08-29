package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * SQLite helper for session audit logs and user session records.
 * Demonstrates strict query building, column whitelisting (projection map),
 * row predicates, query bounding (LIMIT), and time-based record eviction.
 */
public class SessionDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "session_guardian.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_SESSIONS = "user_sessions";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_USER_ID = "user_id";
    public static final String COLUMN_SESSION_TOKEN_HASH = "token_hash";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_EXPIRES_AT = "expires_at";
    public static final String COLUMN_STATUS = "status";

    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_USER_ID, COLUMN_USER_ID);
        PROJECTION_MAP.put(COLUMN_SESSION_TOKEN_HASH, COLUMN_SESSION_TOKEN_HASH);
        PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
        PROJECTION_MAP.put(COLUMN_EXPIRES_AT, COLUMN_EXPIRES_AT);
        PROJECTION_MAP.put(COLUMN_STATUS, COLUMN_STATUS);
    }

    public SessionDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_SESSIONS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_USER_ID + " TEXT NOT NULL, " +
                COLUMN_SESSION_TOKEN_HASH + " TEXT NOT NULL, " +
                COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                COLUMN_EXPIRES_AT + " INTEGER NOT NULL, " +
                COLUMN_STATUS + " TEXT NOT NULL);";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
        onCreate(db);
    }

    /**
     * Records a new session with an explicit expiration timestamp.
     */
    public long insertSessionRecord(String userId, String tokenHash, long createdAt, long expiresAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USER_ID, userId);
        values.put(COLUMN_SESSION_TOKEN_HASH, tokenHash);
        values.put(COLUMN_CREATED_AT, createdAt);
        values.put(COLUMN_EXPIRES_AT, expiresAt);
        values.put(COLUMN_STATUS, "ACTIVE");

        return db.insert(TABLE_SESSIONS, null, values);
    }

    /**
     * Queries active sessions using SQLiteQueryBuilder with strict column whitelisting,
     * row predicates, and bounded result size (LIMIT 1).
     */
    public Cursor queryActiveUserSession(String userId, long currentTime) {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_SESSIONS);

        // Strict column whitelisting via Projection Map to prevent SQL injection or leaking extra columns
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        // Whitelisted columns to query
        String[] projection = new String[]{
                COLUMN_USER_ID,
                COLUMN_SESSION_TOKEN_HASH,
                COLUMN_EXPIRES_AT,
                COLUMN_STATUS
        };

        // Row-level predicate: user match AND session active AND not expired
        String selection = COLUMN_USER_ID + " = ? AND " + COLUMN_STATUS + " = ? AND " + COLUMN_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[]{userId, "ACTIVE", String.valueOf(currentTime)};

        // Bound result set to at most 1 row to enforce data minimization
        return builder.query(db, projection, selection, selectionArgs, null, null, COLUMN_EXPIRES_AT + " DESC", "1");
    }

    /**
     * Time-based expiry cleanup: Purges expired or revoked session records from database.
     */
    public int purgeExpiredSessions(long currentTime) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = COLUMN_EXPIRES_AT + " <= ? OR " + COLUMN_STATUS + " = ?";
        String[] whereArgs = new String[]{String.valueOf(currentTime), "REVOKED"};
        int count = db.delete(TABLE_SESSIONS, whereClause, whereArgs);
        AppLogger.i("SessionDatabaseHelper", "Purged expired/revoked database sessions: " + count);
        return count;
    }

    /**
     * Completely revokes and clears user sessions for a specific user ID on logout or reset.
     */
    public void revokeAllUserSessions(String userId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, "REVOKED");
        db.update(TABLE_SESSIONS, values, COLUMN_USER_ID + " = ?", new String[]{userId});
        purgeExpiredSessions(System.currentTimeMillis() + 100000); // Trigger immediate cleanup
    }
}

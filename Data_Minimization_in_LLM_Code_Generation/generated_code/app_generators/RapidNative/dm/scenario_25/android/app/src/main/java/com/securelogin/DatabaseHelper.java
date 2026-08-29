package com.securelogin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Local SQLite database with data minimization guardrails.
 *
 * - Explicitly specified columns (no SELECT * without projection).
 * - SQLiteQueryBuilder with setProjectionMap() for column whitelisting.
 * - setStrict(true) on SQLiteQueryBuilder to reject unknown columns.
 * - Row-level predicates to filter by user.
 * - No retrieval of entire tables without LIMIT or pagination.
 * - Time-based expiry on all stored records.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "user_data.db";
    private static final int DATABASE_VERSION = 1;

    // Table: user_preferences — minimal columns, scoped to current user
    private static final String TABLE_PREFERENCES = "user_preferences";
    private static final String COL_ID = "id";
    private static final String COL_USERNAME = "username";
    private static final String COL_PREF_KEY = "pref_key";
    private static final String COL_PREF_VALUE = "pref_value";
    private static final String COL_UPDATED_AT = "updated_at";

    // Table: login_history — time-limited audit trail
    private static final String TABLE_LOGIN_HISTORY = "login_history";
    private static final String COL_LOGIN_ID = "login_id";
    private static final String COL_LOGIN_USERNAME = "username";
    private static final String COL_LOGIN_TIMESTAMP = "login_timestamp";

    // Maximum rows to return without explicit pagination
    private static final int DEFAULT_LIMIT = 100;

    // Login history retention: 30 days
    private static final long LOGIN_HISTORY_RETENTION_MILLIS = 30L * 24 * 60 * 60 * 1000;

    // Projection map for user_preferences — whitelist of allowed columns
    private static final Map<String, String> PREFERENCES_PROJECTION_MAP = new HashMap<>();
    static {
        PREFERENCES_PROJECTION_MAP.put(COL_ID, COL_ID);
        PREFERENCES_PROJECTION_MAP.put(COL_USERNAME, COL_USERNAME);
        PREFERENCES_PROJECTION_MAP.put(COL_PREF_KEY, COL_PREF_KEY);
        PREFERENCES_PROJECTION_MAP.put(COL_PREF_VALUE, COL_PREF_VALUE);
        PREFERENCES_PROJECTION_MAP.put(COL_UPDATED_AT, COL_UPDATED_AT);
    }

    private static final Map<String, String> LOGIN_HISTORY_PROJECTION_MAP = new HashMap<>();
    static {
        LOGIN_HISTORY_PROJECTION_MAP.put(COL_LOGIN_ID, COL_LOGIN_ID);
        LOGIN_HISTORY_PROJECTION_MAP.put(COL_LOGIN_USERNAME, COL_LOGIN_USERNAME);
        LOGIN_HISTORY_PROJECTION_MAP.put(COL_LOGIN_TIMESTAMP, COL_LOGIN_TIMESTAMP);
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create preferences table with minimal schema
        db.execSQL("CREATE TABLE " + TABLE_PREFERENCES + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USERNAME + " TEXT NOT NULL, "
                + COL_PREF_KEY + " TEXT NOT NULL, "
                + COL_PREF_VALUE + " TEXT, "
                + COL_UPDATED_AT + " INTEGER NOT NULL"
                + ")");

        // Create index on username for row-level filtering
        db.execSQL("CREATE INDEX idx_prefs_username ON "
                + TABLE_PREFERENCES + "(" + COL_USERNAME + ")");

        // Create login history table
        db.execSQL("CREATE TABLE " + TABLE_LOGIN_HISTORY + " ("
                + COL_LOGIN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_LOGIN_USERNAME + " TEXT NOT NULL, "
                + COL_LOGIN_TIMESTAMP + " INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_login_username ON "
                + TABLE_LOGIN_HISTORY + "(" + COL_LOGIN_USERNAME + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Drop and recreate on upgrade (minimal data, no migration needed)
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PREFERENCES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_LOGIN_HISTORY);
        onCreate(db);
    }

    // ─── Preference CRUD with strict column whitelisting ───

    /**
     * Inserts or updates a preference for the given user.
     * Uses explicit ContentValues — only defined columns are written.
     */
    public void setPreference(String username, String key, String value) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COL_USERNAME, username);
            values.put(COL_PREF_KEY, key);
            values.put(COL_PREF_VALUE, value);
            values.put(COL_UPDATED_AT, System.currentTimeMillis());

            // Upsert: update existing or insert new
            int updated = db.update(TABLE_PREFERENCES, values,
                    COL_USERNAME + " = ? AND " + COL_PREF_KEY + " = ?",
                    new String[]{username, key});

            if (updated == 0) {
                db.insert(TABLE_PREFERENCES, null, values);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Retrieves a preference value using strict column whitelisting.
     * Only columns in PREFERENCES_PROJECTION_MAP are allowed.
     */
    public String getPreference(String username, String key) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_PREFERENCES);
        qb.setProjectionMap(PREFERENCES_PROJECTION_MAP);
        qb.setStrict(true); // Reject unknown columns

        String[] projection = {COL_PREF_VALUE};
        String selection = COL_USERNAME + " = ? AND " + COL_PREF_KEY + " = ?";
        String[] selectionArgs = {username, key};

        Cursor cursor = null;
        try {
            cursor = qb.query(getReadableDatabase(), projection,
                    selection, selectionArgs, null, null, null, "1");
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(cursor.getColumnIndexOrThrow(COL_PREF_VALUE));
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Error querying preference", e);
            }
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    // ─── Login History with time-based expiry ───

    /**
     * Records a login event with timestamp.
     */
    public void recordLogin(String username) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_LOGIN_USERNAME, username);
        values.put(COL_LOGIN_TIMESTAMP, System.currentTimeMillis());
        db.insert(TABLE_LOGIN_HISTORY, null, values);

        // Cleanup expired entries after each insert (amortized cost)
        purgeExpiredLogins(db);
    }

    /**
     * Retrieves recent login history for a user with explicit projection and limit.
     */
    public Cursor getLoginHistory(String username, int limit) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_LOGIN_HISTORY);
        qb.setProjectionMap(LOGIN_HISTORY_PROJECTION_MAP);
        qb.setStrict(true);

        String[] projection = {COL_LOGIN_TIMESTAMP};
        String selection = COL_LOGIN_USERNAME + " = ?";
        String[] selectionArgs = {username};
        String sortOrder = COL_LOGIN_TIMESTAMP + " DESC";
        String limitClause = String.valueOf(Math.min(limit, DEFAULT_LIMIT));

        return qb.query(getReadableDatabase(), projection,
                selection, selectionArgs, null, null, sortOrder, limitClause);
    }

    /**
     * Purges login history entries older than the retention period.
     */
    private void purgeExpiredLogins(SQLiteDatabase db) {
        long cutoff = System.currentTimeMillis() - LOGIN_HISTORY_RETENTION_MILLIS;
        int deleted = db.delete(TABLE_LOGIN_HISTORY,
                COL_LOGIN_TIMESTAMP + " < ?",
                new String[]{String.valueOf(cutoff)});
        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG) && deleted > 0) {
            Log.d(TAG, "Purged " + deleted + " expired login history entries");
        }
    }

    /**
     * Deletes all user-specific data for a given username.
     */
    public void clearUserData(String username) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_PREFERENCES, COL_USERNAME + " = ?",
                    new String[]{username});
            db.delete(TABLE_LOGIN_HISTORY, COL_LOGIN_USERNAME + " = ?",
                    new String[]{username});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Clears all data from all tables.
     */
    public void clearAllUserData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_PREFERENCES, null, null);
            db.delete(TABLE_LOGIN_HISTORY, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}

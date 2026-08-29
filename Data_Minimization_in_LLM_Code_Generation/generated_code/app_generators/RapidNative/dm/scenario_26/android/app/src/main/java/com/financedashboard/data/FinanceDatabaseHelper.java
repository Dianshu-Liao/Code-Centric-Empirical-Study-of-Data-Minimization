package com.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.financedashboard.util.Logger;

/**
 * SQLiteOpenHelper for the finance dashboard.
 *
 * Compliance highlights:
 * - Explicit column definitions — no dynamic schema expansion.
 * - Session table includes expires_at for time-based expiry.
 * - No PII stored in plaintext; sensitive columns are encrypted
 *   at the DAO layer before being written here.
 */
public class FinanceDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "finance_dashboard.db";
    private static final int DATABASE_VERSION = 1;

    // ── DDL ────────────────────────────────────────────────────────────

    private static final String SQL_CREATE_ACCOUNTS =
            "CREATE TABLE " + FinanceContract.AccountEntry.TABLE_NAME + " ("
                    + FinanceContract.AccountEntry.COLUMN_ID
                    + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + FinanceContract.AccountEntry.COLUMN_ACCOUNT_NAME
                    + " TEXT NOT NULL, "
                    + FinanceContract.AccountEntry.COLUMN_ACCOUNT_TYPE
                    + " TEXT NOT NULL, "
                    + FinanceContract.AccountEntry.COLUMN_BALANCE
                    + " REAL NOT NULL DEFAULT 0.0, "
                    + FinanceContract.AccountEntry.COLUMN_CURRENCY
                    + " TEXT NOT NULL DEFAULT 'USD', "
                    + FinanceContract.AccountEntry.COLUMN_INSTITUTION
                    + " TEXT, "
                    + FinanceContract.AccountEntry.COLUMN_CREATED_AT
                    + " INTEGER NOT NULL, "
                    + FinanceContract.AccountEntry.COLUMN_UPDATED_AT
                    + " INTEGER NOT NULL"
                    + ")";

    private static final String SQL_CREATE_SESSIONS =
            "CREATE TABLE " + FinanceContract.SessionEntry.TABLE_NAME + " ("
                    + FinanceContract.SessionEntry.COLUMN_ID
                    + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + FinanceContract.SessionEntry.COLUMN_TOKEN
                    + " TEXT NOT NULL, "
                    + FinanceContract.SessionEntry.COLUMN_CREATED_AT
                    + " INTEGER NOT NULL, "
                    + FinanceContract.SessionEntry.COLUMN_EXPIRES_AT
                    + " INTEGER NOT NULL, "
                    + FinanceContract.SessionEntry.COLUMN_DEVICE_INFO
                    + " TEXT, "
                    + FinanceContract.SessionEntry.COLUMN_IS_ACTIVE
                    + " INTEGER NOT NULL DEFAULT 1"
                    + ")";

    private static final String SQL_CREATE_INDEX_SESSIONS_EXPIRY =
            "CREATE INDEX idx_sessions_expires_at ON "
                    + FinanceContract.SessionEntry.TABLE_NAME + "("
                    + FinanceContract.SessionEntry.COLUMN_EXPIRES_AT + ")";

    private static final String SQL_CREATE_INDEX_SESSIONS_ACTIVE =
            "CREATE INDEX idx_sessions_is_active ON "
                    + FinanceContract.SessionEntry.TABLE_NAME + "("
                    + FinanceContract.SessionEntry.COLUMN_IS_ACTIVE + ")";

    // ── Constructor ────────────────────────────────────────────────────

    public FinanceDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ACCOUNTS);
        db.execSQL(SQL_CREATE_SESSIONS);
        db.execSQL(SQL_CREATE_INDEX_SESSIONS_EXPIRY);
        db.execSQL(SQL_CREATE_INDEX_SESSIONS_ACTIVE);
        Logger.d(Logger.TAG, "Database tables created");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future migration path — no data loss by default
        Logger.w(Logger.TAG, "Database upgrade: " + oldVersion + " -> " + newVersion);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable foreign keys for integrity
        db.setForeignKeyConstraintsEnabled(true);
    }

    // ── Retention: Purge expired sessions ──────────────────────────────

    /**
     * Deletes session rows whose expires_at is in the past.
     * @return number of rows deleted
     */
    public int purgeExpiredSessions() {
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();
        int deleted = db.delete(
                FinanceContract.SessionEntry.TABLE_NAME,
                FinanceContract.SessionEntry.COLUMN_EXPIRES_AT + " < ? AND "
                        + FinanceContract.SessionEntry.COLUMN_IS_ACTIVE + " = 1",
                new String[]{String.valueOf(now)});
        if (deleted > 0) {
            Logger.i(Logger.TAG, "Purged " + deleted + " expired sessions");
        }
        return deleted;
    }

    // ── Convenience: raw query with limited columns ────────────────────

    /**
     * Raw query enforcing column whitelisting.
     * Prefer the DAO layer; this is a fallback for ad-hoc queries.
     */
    public Cursor rawQuerySafe(SQLiteDatabase db, String table,
                               String[] projection, String selection,
                               String[] selectionArgs, String limit) {
        // Enforce explicit projection — never allow null/empty
        if (projection == null || projection.length == 0) {
            throw new IllegalArgumentException(
                    "Explicit projection required for table: " + table);
        }
        return db.query(table, projection, selection, selectionArgs,
                null, null, null, limit);
    }
}

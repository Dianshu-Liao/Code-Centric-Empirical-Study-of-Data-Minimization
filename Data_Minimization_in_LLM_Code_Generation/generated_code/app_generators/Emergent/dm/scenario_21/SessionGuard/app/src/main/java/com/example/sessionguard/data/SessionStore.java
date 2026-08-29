package com.example.sessionguard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.sessionguard.session.SessionRecord;

import java.util.HashMap;
import java.util.Map;

/**
 * Data-access layer for the encrypted session table.
 *
 * Compliance (data minimization on app-local databases):
 *  - Queries always request an explicit column projection; {@code SELECT *} is never used.
 *  - {@link SQLiteQueryBuilder#setProjectionMap(Map)} whitelists queryable columns and
 *    {@link SQLiteQueryBuilder#setStrict(boolean)} rejects malformed / injection-prone input.
 *  - Row-level predicates restrict results to still-valid sessions, and a {@code LIMIT}
 *    bounds the result size.
 *  - Expired rows are purged (time-based retention) and all rows are cleared on logout.
 */
public final class SessionStore {

    private final SessionDbHelper helper;

    public SessionStore(Context context) {
        this.helper = new SessionDbHelper(context);
    }

    /** Persists a single active session, replacing any prior row to avoid stale-credential buildup. */
    public void saveSession(SessionRecord record) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(SessionDbHelper.TABLE, null, null);

            ContentValues values = new ContentValues();
            values.put(SessionDbHelper.COL_USERNAME, record.username);
            values.put(SessionDbHelper.COL_IV, record.iv);
            values.put(SessionDbHelper.COL_CIPHERTEXT, record.ciphertext);
            values.put(SessionDbHelper.COL_EXPIRES_AT, record.expiresAtEpochMillis);

            db.insert(SessionDbHelper.TABLE, null, values);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Returns the current non-expired session or {@code null}. */
    public SessionRecord getActiveSession(long nowMillis) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(SessionDbHelper.TABLE);
        qb.setStrict(true);

        // Column whitelist: only these columns may ever be projected.
        Map<String, String> projectionMap = new HashMap<>();
        projectionMap.put(SessionDbHelper.COL_USERNAME, SessionDbHelper.COL_USERNAME);
        projectionMap.put(SessionDbHelper.COL_IV, SessionDbHelper.COL_IV);
        projectionMap.put(SessionDbHelper.COL_CIPHERTEXT, SessionDbHelper.COL_CIPHERTEXT);
        projectionMap.put(SessionDbHelper.COL_EXPIRES_AT, SessionDbHelper.COL_EXPIRES_AT);
        qb.setProjectionMap(projectionMap);

        String[] projection = {
                SessionDbHelper.COL_USERNAME,
                SessionDbHelper.COL_IV,
                SessionDbHelper.COL_CIPHERTEXT,
                SessionDbHelper.COL_EXPIRES_AT
        };
        String selection = SessionDbHelper.COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = { String.valueOf(nowMillis) };

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = qb.query(
                db,
                projection,
                selection,
                selectionArgs,
                /* groupBy */ null,
                /* having */ null,
                /* orderBy */ SessionDbHelper.COL_EXPIRES_AT + " DESC",
                /* limit */ "1");
        try {
            if (cursor != null && cursor.moveToFirst()) {
                String username = cursor.getString(cursor.getColumnIndexOrThrow(SessionDbHelper.COL_USERNAME));
                byte[] iv = cursor.getBlob(cursor.getColumnIndexOrThrow(SessionDbHelper.COL_IV));
                byte[] ciphertext = cursor.getBlob(cursor.getColumnIndexOrThrow(SessionDbHelper.COL_CIPHERTEXT));
                long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(SessionDbHelper.COL_EXPIRES_AT));
                return new SessionRecord(username, iv, ciphertext, expiresAt);
            }
            return null;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    /** Time-based retention: delete records whose expiry has passed. */
    public int purgeExpired(long nowMillis) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(
                SessionDbHelper.TABLE,
                SessionDbHelper.COL_EXPIRES_AT + " <= ?",
                new String[]{ String.valueOf(nowMillis) });
    }

    /** Full cleanup on logout / account deletion / credential reset. */
    public void clearAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(SessionDbHelper.TABLE, null, null);
    }
}

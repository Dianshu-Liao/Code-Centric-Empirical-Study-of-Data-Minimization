package com.example.otpvault.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.otpvault.data.OtpContract.OtpEntryTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository for the local OTP store.
 *
 * Compliance notes (data minimization for app-local databases):
 * <ul>
 *     <li>Every query specifies an explicit column projection; whole-table selects
 *         ({@code SELECT *}) are never issued.</li>
 *     <li>Row-level predicates (selection clauses) restrict results, and {@code LIMIT}
 *         bounds the returned size.</li>
 *     <li>{@link SQLiteQueryBuilder} is used with {@link SQLiteQueryBuilder#setProjectionMap}
 *         (column whitelisting) and {@link SQLiteQueryBuilder#setStrict}(true).</li>
 *     <li>The list projection excludes the ciphertext entirely; the encrypted payload
 *         is only fetched for a single row on an authenticated reveal.</li>
 *     <li>{@link #deleteExpired} and {@link #deleteAll} enforce time-based expiry and
 *         full cleanup on logout / reset.</li>
 * </ul>
 */
public final class OtpRepository {

    private static final int MAX_ACTIVE_ROWS = 100;

    // Column whitelist for list queries (no ciphertext exposed here).
    private static final Map<String, String> LIST_PROJECTION_MAP = new HashMap<>();
    // Column whitelist for a single authenticated reveal (payload included).
    private static final Map<String, String> REVEAL_PROJECTION_MAP = new HashMap<>();

    static {
        LIST_PROJECTION_MAP.put(OtpEntryTable._ID, OtpEntryTable._ID);
        LIST_PROJECTION_MAP.put(OtpEntryTable.COLUMN_LABEL, OtpEntryTable.COLUMN_LABEL);
        LIST_PROJECTION_MAP.put(OtpEntryTable.COLUMN_EXPIRES_AT, OtpEntryTable.COLUMN_EXPIRES_AT);

        REVEAL_PROJECTION_MAP.put(OtpEntryTable._ID, OtpEntryTable._ID);
        REVEAL_PROJECTION_MAP.put(OtpEntryTable.COLUMN_LABEL, OtpEntryTable.COLUMN_LABEL);
        REVEAL_PROJECTION_MAP.put(OtpEntryTable.COLUMN_IV, OtpEntryTable.COLUMN_IV);
        REVEAL_PROJECTION_MAP.put(OtpEntryTable.COLUMN_CIPHERTEXT, OtpEntryTable.COLUMN_CIPHERTEXT);
        REVEAL_PROJECTION_MAP.put(OtpEntryTable.COLUMN_EXPIRES_AT, OtpEntryTable.COLUMN_EXPIRES_AT);
    }

    private final OtpDbHelper dbHelper;

    public OtpRepository(Context context) {
        this.dbHelper = new OtpDbHelper(context.getApplicationContext());
    }

    public long insert(String label, String ivBase64, String ciphertextBase64,
                       long createdAt, long expiresAt) {
        ContentValues values = new ContentValues();
        values.put(OtpEntryTable.COLUMN_LABEL, label);
        values.put(OtpEntryTable.COLUMN_IV, ivBase64);
        values.put(OtpEntryTable.COLUMN_CIPHERTEXT, ciphertextBase64);
        values.put(OtpEntryTable.COLUMN_CREATED_AT, createdAt);
        values.put(OtpEntryTable.COLUMN_EXPIRES_AT, expiresAt);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.insert(OtpEntryTable.TABLE_NAME, null, values);
    }

    /** Returns only currently-valid (non-expired) rows, minimal columns, bounded size. */
    public List<OtpEntry> queryActive(long now) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(OtpEntryTable.TABLE_NAME);
        qb.setProjectionMap(LIST_PROJECTION_MAP);
        qb.setStrict(true);

        String[] projection = {
                OtpEntryTable._ID,
                OtpEntryTable.COLUMN_LABEL,
                OtpEntryTable.COLUMN_EXPIRES_AT
        };
        String selection = OtpEntryTable.COLUMN_EXPIRES_AT + " > ?";
        String[] selectionArgs = {String.valueOf(now)};

        List<OtpEntry> entries = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = qb.query(db, projection, selection, selectionArgs,
                null, null, OtpEntryTable.COLUMN_EXPIRES_AT + " ASC",
                String.valueOf(MAX_ACTIVE_ROWS))) {
            int idIdx = c.getColumnIndexOrThrow(OtpEntryTable._ID);
            int labelIdx = c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_LABEL);
            int expIdx = c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_EXPIRES_AT);
            while (c.moveToNext()) {
                entries.add(new OtpEntry(c.getLong(idIdx), c.getString(labelIdx), c.getLong(expIdx)));
            }
        }
        return entries;
    }

    /** Loads the encrypted payload for exactly one non-expired row (LIMIT 1). */
    public OtpEntry findPayloadById(long id, long now) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(OtpEntryTable.TABLE_NAME);
        qb.setProjectionMap(REVEAL_PROJECTION_MAP);
        qb.setStrict(true);

        String[] projection = {
                OtpEntryTable._ID,
                OtpEntryTable.COLUMN_LABEL,
                OtpEntryTable.COLUMN_IV,
                OtpEntryTable.COLUMN_CIPHERTEXT,
                OtpEntryTable.COLUMN_EXPIRES_AT
        };
        String selection = OtpEntryTable._ID + " = ? AND " + OtpEntryTable.COLUMN_EXPIRES_AT + " > ?";
        String[] selectionArgs = {String.valueOf(id), String.valueOf(now)};

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = qb.query(db, projection, selection, selectionArgs,
                null, null, null, "1")) {
            if (c.moveToFirst()) {
                return new OtpEntry(
                        c.getLong(c.getColumnIndexOrThrow(OtpEntryTable._ID)),
                        c.getString(c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_LABEL)),
                        c.getLong(c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_EXPIRES_AT)),
                        c.getString(c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_IV)),
                        c.getString(c.getColumnIndexOrThrow(OtpEntryTable.COLUMN_CIPHERTEXT)));
            }
        }
        return null;
    }

    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(OtpEntryTable.TABLE_NAME,
                OtpEntryTable._ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Time-based expiry cleanup for all records past their TTL. */
    public int deleteExpired(long now) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(OtpEntryTable.TABLE_NAME,
                OtpEntryTable.COLUMN_EXPIRES_AT + " <= ?", new String[]{String.valueOf(now)});
    }

    /** Full local cleanup used on logout / credential reset. */
    public int deleteAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(OtpEntryTable.TABLE_NAME, "1", null);
    }
}

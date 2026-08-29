package com.otpverifier.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import com.otpverifier.BuildConfig;

import java.util.HashMap;
import java.util.Map;

/**
 * Minimal SQLite helper for one-time verification codes.
 *
 * Columns are deliberately narrow:
 *   - _id            : auto-increment row identifier
 *   - code           : the verification code itself
 *   - sender         : origin label (e.g. app name, masked phone) – stored only when user-visible
 *   - received_at_ms : epoch-millis when the code was captured
 *   - expires_at_ms  : epoch-millis after which the code MUST be purged
 *   - is_used        : 0 = unused, 1 = already consumed
 *
 * No PII beyond the bare minimum needed for the user to identify the code source.
 */
public class OTPDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "OTPDatabaseHelper";

    private static final String DATABASE_NAME    = "otp_verifier.db";
    private static final int    DATABASE_VERSION = 1;

    /* ----- table ----- */
    static final String TABLE_OTP = "otp_codes";

    /* ----- columns (whitelist) ----- */
    public static final String COL_ID             = "_id";
    public static final String COL_CODE           = "code";
    public static final String COL_SENDER         = "sender";
    public static final String COL_RECEIVED_AT_MS = "received_at_ms";
    public static final String COL_EXPIRES_AT_MS  = "expires_at_ms";
    public static final String COL_IS_USED        = "is_used";

    /** Purpose-built projection map restricting what queries may return. */
    private static final Map<String, String> sProjectionMap = buildProjectionMap();

    private static Map<String, String> buildProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(COL_ID,             COL_ID);
        map.put(COL_CODE,           COL_CODE);
        map.put(COL_SENDER,         COL_SENDER);
        map.put(COL_RECEIVED_AT_MS, COL_RECEIVED_AT_MS);
        map.put(COL_EXPIRES_AT_MS,  COL_EXPIRES_AT_MS);
        map.put(COL_IS_USED,        COL_IS_USED);
        return map;
    }

    /* ----- DDL ----- */
    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_OTP + " ("
                    + COL_ID             + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_CODE           + " TEXT    NOT NULL, "
                    + COL_SENDER         + " TEXT, "
                    + COL_RECEIVED_AT_MS + " INTEGER NOT NULL, "
                    + COL_EXPIRES_AT_MS  + " INTEGER NOT NULL, "
                    + COL_IS_USED        + " INTEGER NOT NULL DEFAULT 0"
                    + ")";

    /* ----- time-to-live ----- */
    /** Default validity window: 5 minutes. */
    public static final long DEFAULT_TTL_MS = 5 * 60 * 1000L;

    public OTPDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Database helper instantiated");
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 → future: add migration logic here.
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_OTP);
        onCreate(db);
    }

    // -------------------------------------------------------------------------
    //  Public helpers that enforce column whitelisting
    // -------------------------------------------------------------------------

    /**
     * Insert a new verification code.
     *
     * @return the row id, or -1 on failure.
     */
    public long insertCode(String code, String sender, long receivedAtMs, long ttlMs) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CODE,           code);
        values.put(COL_SENDER,         sender);
        values.put(COL_RECEIVED_AT_MS, receivedAtMs);
        values.put(COL_EXPIRES_AT_MS,  receivedAtMs + ttlMs);
        values.put(COL_IS_USED,        0);

        long rowId = db.insert(TABLE_OTP, null, values);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Inserted row " + rowId);
        }
        return rowId;
    }

    /**
     * Query ALL unexpired, unused codes ordered newest-first.
     *
     * Uses {@link SQLiteQueryBuilder} with strict projection mapping so callers
     * cannot accidentally leak columns.
     */
    public Cursor queryActiveCodes() {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_OTP);
        qb.setProjectionMap(sProjectionMap);
        qb.setStrict(true);

        long now = System.currentTimeMillis();
        String selection = COL_EXPIRES_AT_MS + " > ? AND " + COL_IS_USED + " = 0";
        String[] selectionArgs = { String.valueOf(now) };

        return qb.query(db, null, selection, selectionArgs, null, null, COL_RECEIVED_AT_MS + " DESC", "50");
    }

    /**
     * Mark a code as consumed (used).
     */
    public int markAsUsed(long rowId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_IS_USED, 1);
        return db.update(TABLE_OTP, values, COL_ID + " = ?", new String[]{ String.valueOf(rowId) });
    }

    /**
     * Purge ALL expired codes.
     *
     * @return number of rows deleted.
     */
    public int purgeExpired() {
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();
        int deleted = db.delete(TABLE_OTP,
                COL_EXPIRES_AT_MS + " <= ?",
                new String[]{ String.valueOf(now) });
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Purged " + deleted + " expired code(s)");
        }
        return deleted;
    }

    /**
     * Delete every row – invoked on logout / credential reset / account deletion.
     */
    public int deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(TABLE_OTP, null, null);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Deleted all " + deleted + " row(s)");
        }
        return deleted;
    }
}

package com.bugreporter.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.bugreporter.security.CryptoManager;
import com.bugreporter.util.LogUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encrypted SQLite helper for bug reports.
 * <p>
 * Every column value (except the rowid alias) is encrypted at rest using AES‑GCM
 * via {@link CryptoManager}. Queries use {@link SQLiteQueryBuilder} with
 * {@code setStrict(true)} and a column projection map to prevent accidental
 * wildcard selects.
 * <p>
 * Retention: submitted reports are auto‑purged after 30 days.
 */
public class BugReportDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "BugReportDbHelper";
    private static final String DB_NAME = "bugreports.db";
    private static final int DB_VERSION = 1;

    /** 30‑day retention for submitted reports (milliseconds). */
    private static final long SUBMITTED_RETENTION_MS = 30L * 24 * 60 * 60 * 1000;

    private final CryptoManager crypto;

    /** Column projection map used by SQLiteQueryBuilder. */
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(BugReportContract.Columns._ID,
                BugReportContract.Columns._ID);
        PROJECTION_MAP.put(BugReportContract.Columns.TITLE,
                BugReportContract.Columns.TITLE);
        PROJECTION_MAP.put(BugReportContract.Columns.DESCRIPTION,
                BugReportContract.Columns.DESCRIPTION);
        PROJECTION_MAP.put(BugReportContract.Columns.STEPS_TO_REPRODUCE,
                BugReportContract.Columns.STEPS_TO_REPRODUCE);
        PROJECTION_MAP.put(BugReportContract.Columns.SEVERITY,
                BugReportContract.Columns.SEVERITY);
        PROJECTION_MAP.put(BugReportContract.Columns.DEVICE_MODEL,
                BugReportContract.Columns.DEVICE_MODEL);
        PROJECTION_MAP.put(BugReportContract.Columns.ANDROID_VERSION,
                BugReportContract.Columns.ANDROID_VERSION);
        PROJECTION_MAP.put(BugReportContract.Columns.APP_VERSION,
                BugReportContract.Columns.APP_VERSION);
        PROJECTION_MAP.put(BugReportContract.Columns.INSTANCE_ID,
                BugReportContract.Columns.INSTANCE_ID);
        PROJECTION_MAP.put(BugReportContract.Columns.CREATED_AT,
                BugReportContract.Columns.CREATED_AT);
        PROJECTION_MAP.put(BugReportContract.Columns.SUBMITTED,
                BugReportContract.Columns.SUBMITTED);
    }

    public BugReportDbHelper(android.content.Context context, CryptoManager crypto) {
        super(context, DB_NAME, null, DB_VERSION);
        this.crypto = crypto;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(BugReportContract.SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL(BugReportContract.SQL_DELETE_TABLE);
        onCreate(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable foreign keys / secure delete
        db.execSQL("PRAGMA secure_delete = ON");
    }

    // ---------- insert ----------

    public long insert(BugReport report) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = encryptValues(toContentValues(report));
        long rowId = db.insert(BugReportContract.TABLE_NAME, null, cv);
        if (LogUtils.isDebug()) {
            LogUtils.d(TAG, "inserted report rowId=" + rowId);
        }
        return rowId;
    }

    // ---------- query (with strict column whitelisting) ----------

    /**
     * Returns all unsent reports ordered newest‑first.
     * Uses {@link SQLiteQueryBuilder} with strict projection enforcement.
     */
    public List<BugReport> getUnsentReports() {
        purgeExpiredSubmitted();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(BugReportContract.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        String selection = BugReportContract.Columns.SUBMITTED + " = ?";
        String[] selectionArgs = {"0"};
        String sortOrder = BugReportContract.Columns.CREATED_AT + " DESC";

        Cursor cursor = qb.query(db,
                BugReportContract.ALLOWED_PROJECTION,
                selection,
                selectionArgs,
                null,  // groupBy
                null,  // having
                sortOrder,
                "50"   // LIMIT — bound result size
        );

        List<BugReport> reports = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                reports.add(cursorToReport(cursor));
            }
        } finally {
            cursor.close();
        }
        return reports;
    }

    /**
     * Returns all reports (including submitted) with a row limit.
     */
    public List<BugReport> getAllReports(int limit) {
        purgeExpiredSubmitted();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(BugReportContract.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        String sortOrder = BugReportContract.Columns.CREATED_AT + " DESC";

        Cursor cursor = qb.query(db,
                BugReportContract.ALLOWED_PROJECTION,
                null,
                null,
                null,
                null,
                sortOrder,
                String.valueOf(Math.min(limit, 100))
        );

        List<BugReport> reports = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                reports.add(cursorToReport(cursor));
            }
        } finally {
            cursor.close();
        }
        return reports;
    }

    // ---------- update ----------

    public int markSubmitted(String reportId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(BugReportContract.Columns.SUBMITTED, 1);
        // encrypt the "1" value
        cv = encryptValues(cv);
        int rows = db.update(
                BugReportContract.TABLE_NAME,
                cv,
                BugReportContract.Columns.ID + " = ?",
                new String[]{reportId}
        );
        if (LogUtils.isDebug()) {
            LogUtils.d(TAG, "markSubmitted id=" + reportId + " rows=" + rows);
        }
        return rows;
    }

    // ---------- delete (retention) ----------

    /**
     * Purges submitted reports older than {@link #SUBMITTED_RETENTION_MS}.
     */
    public int purgeExpiredSubmitted() {
        SQLiteDatabase db = getWritableDatabase();
        long cutoff = System.currentTimeMillis() - SUBMITTED_RETENTION_MS;
        int deleted = db.delete(
                BugReportContract.TABLE_NAME,
                BugReportContract.Columns.SUBMITTED + " = ? AND "
                        + BugReportContract.Columns.CREATED_AT + " < ?",
                new String[]{"1", String.valueOf(cutoff)}
        );
        if (LogUtils.isDebug() && deleted > 0) {
            LogUtils.d(TAG, "purged " + deleted + " expired submitted reports");
        }
        return deleted;
    }

    /**
     * Deletes all local data — called on logout / credential reset.
     */
    public void deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(BugReportContract.TABLE_NAME, null, null);
        if (LogUtils.isDebug()) {
            LogUtils.d(TAG, "all reports deleted");
        }
    }

    // ---------- encryption helpers ----------

    private ContentValues toContentValues(BugReport r) {
        ContentValues cv = new ContentValues();
        cv.put(BugReportContract.Columns.ID, r.getId());
        cv.put(BugReportContract.Columns.TITLE, r.getTitle());
        cv.put(BugReportContract.Columns.DESCRIPTION, r.getDescription());
        cv.put(BugReportContract.Columns.STEPS_TO_REPRODUCE, r.getStepsToReproduce());
        cv.put(BugReportContract.Columns.SEVERITY, r.getSeverity());
        cv.put(BugReportContract.Columns.DEVICE_MODEL, r.getDeviceModel());
        cv.put(BugReportContract.Columns.ANDROID_VERSION, r.getAndroidVersion());
        cv.put(BugReportContract.Columns.APP_VERSION, r.getAppVersion());
        cv.put(BugReportContract.Columns.INSTANCE_ID, r.getInstanceId());
        cv.put(BugReportContract.Columns.CREATED_AT, r.getCreatedAt());
        cv.put(BugReportContract.Columns.SUBMITTED, r.isSubmitted() ? 1 : 0);
        return cv;
    }

    private ContentValues encryptValues(ContentValues cv) {
        ContentValues encrypted = new ContentValues(cv.size());
        for (Map.Entry<String, Object> entry : cv.valueSet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value == null) {
                encrypted.putNull(key);
            } else {
                String plain = value.toString();
                encrypted.put(key, crypto.encrypt(plain));
            }
        }
        return encrypted;
    }

    private BugReport cursorToReport(Cursor c) {
        return new BugReport.Builder()
                .setId(decryptString(c, BugReportContract.Columns.ID))
                .setTitle(decryptString(c, BugReportContract.Columns.TITLE))
                .setDescription(decryptString(c, BugReportContract.Columns.DESCRIPTION))
                .setStepsToReproduce(decryptString(c, BugReportContract.Columns.STEPS_TO_REPRODUCE))
                .setSeverity(decryptString(c, BugReportContract.Columns.SEVERITY))
                .setDeviceModel(decryptString(c, BugReportContract.Columns.DEVICE_MODEL))
                .setAndroidVersion(decryptInt(c, BugReportContract.Columns.ANDROID_VERSION))
                .setAppVersion(decryptString(c, BugReportContract.Columns.APP_VERSION))
                .setInstanceId(decryptString(c, BugReportContract.Columns.INSTANCE_ID))
                .setCreatedAt(decryptLong(c, BugReportContract.Columns.CREATED_AT))
                .setSubmitted(decryptInt(c, BugReportContract.Columns.SUBMITTED) == 1)
                .build();
    }

    private String decryptString(Cursor c, String column) {
        int idx = c.getColumnIndexOrThrow(column);
        if (c.isNull(idx)) return null;
        return crypto.decrypt(c.getString(idx));
    }

    private int decryptInt(Cursor c, String column) {
        String val = decryptString(c, column);
        if (val == null) return 0;
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private long decryptLong(Cursor c, String column) {
        String val = decryptString(c, column);
        if (val == null) return 0L;
        try {
            return Long.parseLong(val);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}

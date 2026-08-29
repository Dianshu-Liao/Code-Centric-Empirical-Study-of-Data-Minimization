package com.example.fileprocessor.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight SQLite helper for persisting file-processing records.
 *
 * Data-minimization practices applied:
 * - Only the columns defined in {@link ProcessingRecord.Columns} are stored.
 * - Full file paths and raw file contents are never persisted.
 * - {@link SQLiteQueryBuilder#setProjectionMap} enforces column whitelisting.
 * - {@link SQLiteQueryBuilder#setStrict(boolean)} is enabled to reject
 *   unrecognized column references.
 * - Queries always specify an explicit projection and a LIMIT clause.
 * - Records older than 30 days are pruned on every insert to enforce
 *   a time-based retention policy.
 */
public final class ProcessingDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "file_processor.db";
    private static final int DATABASE_VERSION = 1;

    private static final int MAX_RECORD_AGE_DAYS = 30;
    private static final int QUERY_LIMIT = 200;

    @Nullable
    private static volatile ProcessingDatabaseHelper instance;

    @NonNull
    public static synchronized ProcessingDatabaseHelper getInstance(@NonNull Context context) {
        if (instance == null) {
            instance = new ProcessingDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private ProcessingDatabaseHelper(@NonNull Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(@NonNull SQLiteDatabase db) {
        db.execSQL(ProcessingRecord.CREATE_TABLE);
    }

    @Override
    public void onUpgrade(@NonNull SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ProcessingRecord.Columns.TABLE_NAME);
        onCreate(db);
    }

    /**
     * Insert a processing record and prune expired rows.
     */
    public long insert(@NonNull ProcessingRecord record) {
        SQLiteDatabase db = getWritableDatabase();
        long rowId = db.insert(ProcessingRecord.Columns.TABLE_NAME, null,
                record.toContentValues());

        // Enforce time-based retention: delete records older than MAX_RECORD_AGE_DAYS.
        long cutoffMs = System.currentTimeMillis() - (MAX_RECORD_AGE_DAYS * 24L * 3600L * 1000L);
        db.delete(ProcessingRecord.Columns.TABLE_NAME,
                ProcessingRecord.Columns.PROCESSED_AT_MS + " < ?",
                new String[]{String.valueOf(cutoffMs)});

        return rowId;
    }

    /**
     * Update progress and status for an existing record.
     */
    public int updateProgress(long recordId, int progressPercent, @NonNull String status) {
        SQLiteDatabase db = getWritableDatabase();
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put(ProcessingRecord.Columns.PROGRESS_PERCENT, progressPercent);
        cv.put(ProcessingRecord.Columns.STATUS, status);
        return db.update(ProcessingRecord.Columns.TABLE_NAME, cv,
                ProcessingRecord.Columns._ID + " = ?",
                new String[]{String.valueOf(recordId)});
    }

    /**
     * Query records with an explicit projection, row-limiting selection,
     * and a hard LIMIT.
     */
    @NonNull
    public List<ProcessingRecord> queryRecent(int limit) {
        int effectiveLimit = Math.min(limit, QUERY_LIMIT);

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ProcessingRecord.Columns.TABLE_NAME);
        qb.setProjectionMap(ProcessingRecord.PROJECTION_MAP);
        qb.setStrict(true);   // Reject columns not in the projection map.

        SQLiteDatabase db = getReadableDatabase();

        // Explicit projection — only the columns we need.
        String[] projection = {
                ProcessingRecord.Columns._ID,
                ProcessingRecord.Columns.FILE_NAME,
                ProcessingRecord.Columns.STATUS,
                ProcessingRecord.Columns.PROGRESS_PERCENT,
                ProcessingRecord.Columns.PROCESSED_AT_MS
        };

        Cursor cursor = qb.query(db, projection,
                null /* selection */, null /* selectionArgs */,
                null /* groupBy */, null /* having */,
                ProcessingRecord.Columns.PROCESSED_AT_MS + " DESC",
                String.valueOf(effectiveLimit));

        List<ProcessingRecord> results = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                results.add(ProcessingRecord.fromCursor(cursor));
            }
        } finally {
            cursor.close();
        }
        return results;
    }

    /**
     * Delete all records — invoked on user-triggered data-clear action.
     */
    public int deleteAll() {
        return getWritableDatabase().delete(
                ProcessingRecord.Columns.TABLE_NAME, null, null);
    }
}

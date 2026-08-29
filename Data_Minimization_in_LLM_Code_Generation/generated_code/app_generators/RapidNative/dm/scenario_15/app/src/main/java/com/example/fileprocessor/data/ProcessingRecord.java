package com.example.fileprocessor.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.provider.BaseColumns;

import androidx.annotation.NonNull;

/**
 * Represents a single file-processing record.
 * Stores only the minimal fields required for user continuity:
 * - file name (no full path stored)
 * - processing status
 * - progress percentage
 * - a timestamp
 *
 * No PII, no device identifiers, no raw file content are stored.
 */
public final class ProcessingRecord {

    private final long id;
    @NonNull
    private final String fileName;
    @NonNull
    private final String status;
    private final int progressPercent;
    private final long processedAtMs;

    // ---------- Column names (whitelist) ----------

    public static final class Columns implements BaseColumns {
        public static final String TABLE_NAME = "processing_records";
        public static final String FILE_NAME = "file_name";
        public static final String STATUS = "status";
        public static final String PROGRESS_PERCENT = "progress_percent";
        public static final String PROCESSED_AT_MS = "processed_at_ms";

        private Columns() {}
    }

    // ---------- Projection map for SQLiteQueryBuilder ----------

    public static final java.util.Map<String, String> PROJECTION_MAP = new java.util.HashMap<>();

    static {
        PROJECTION_MAP.put(Columns._ID, Columns._ID);
        PROJECTION_MAP.put(Columns.FILE_NAME, Columns.FILE_NAME);
        PROJECTION_MAP.put(Columns.STATUS, Columns.STATUS);
        PROJECTION_MAP.put(Columns.PROGRESS_PERCENT, Columns.PROGRESS_PERCENT);
        PROJECTION_MAP.put(Columns.PROCESSED_AT_MS, Columns.PROCESSED_AT_MS);
    }

    // ---------- SQL ----------

    static final String CREATE_TABLE =
            "CREATE TABLE " + Columns.TABLE_NAME + " ("
                    + Columns._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Columns.FILE_NAME + " TEXT NOT NULL, "
                    + Columns.STATUS + " TEXT NOT NULL, "
                    + Columns.PROGRESS_PERCENT + " INTEGER NOT NULL DEFAULT 0, "
                    + Columns.PROCESSED_AT_MS + " INTEGER NOT NULL"
                    + ")";

    // ---------- Constructor ----------

    public ProcessingRecord(long id,
                            @NonNull String fileName,
                            @NonNull String status,
                            int progressPercent,
                            long processedAtMs) {
        this.id = id;
        this.fileName = fileName;
        this.status = status;
        this.progressPercent = progressPercent;
        this.processedAtMs = processedAtMs;
    }

    @NonNull
    public ContentValues toContentValues() {
        ContentValues cv = new ContentValues();
        cv.put(Columns.FILE_NAME, fileName);
        cv.put(Columns.STATUS, status);
        cv.put(Columns.PROGRESS_PERCENT, progressPercent);
        cv.put(Columns.PROCESSED_AT_MS, processedAtMs);
        return cv;
    }

    @NonNull
    public static ProcessingRecord fromCursor(@NonNull Cursor cursor) {
        return new ProcessingRecord(
                cursor.getLong(cursor.getColumnIndexOrThrow(Columns._ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(Columns.FILE_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(Columns.STATUS)),
                cursor.getInt(cursor.getColumnIndexOrThrow(Columns.PROGRESS_PERCENT)),
                cursor.getLong(cursor.getColumnIndexOrThrow(Columns.PROCESSED_AT_MS))
        );
    }

    // ---------- Getters ----------

    public long getId() { return id; }

    @NonNull
    public String getFileName() { return fileName; }

    @NonNull
    public String getStatus() { return status; }

    public int getProgressPercent() { return progressPercent; }

    public long getProcessedAtMs() { return processedAtMs; }
}

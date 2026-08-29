package com.example.bugreporter.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.bugreporter.model.PendingReport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Local queue of reports that failed to send, retried when connectivity
 * returns.
 *
 * <p>Query minimization compliance:</p>
 * <ul>
 *   <li>Reads use an explicit column projection ({@code _id}, {@code payload}) —
 *       never {@code SELECT *}.</li>
 *   <li>{@link SQLiteQueryBuilder#setStrict(boolean) setStrict(true)} plus a
 *       {@link SQLiteQueryBuilder#setProjectionMap(Map) projection map}
 *       whitelist the queryable columns.</li>
 *   <li>A row-level predicate excludes expired rows and a {@code LIMIT} bounds
 *       result size.</li>
 *   <li>{@link #purgeExpired()} enforces time-based retention; {@link #clearAll()}
 *       wipes the queue on reset events.</li>
 * </ul>
 */
public final class OfflineReportStore {

    private static final long EXPIRY_MS = 7L * 24 * 60 * 60 * 1000; // 7 days
    private static final int MAX_FETCH = 20;

    private final OfflineReportDbHelper helper;

    public OfflineReportStore(Context context) {
        this.helper = new OfflineReportDbHelper(context);
    }

    public void enqueue(String payload) {
        ContentValues values = new ContentValues();
        values.put(OfflineReportDbHelper.COL_PAYLOAD, payload);
        values.put(OfflineReportDbHelper.COL_CREATED_AT, System.currentTimeMillis());
        helper.getWritableDatabase().insert(OfflineReportDbHelper.TABLE, null, values);
    }

    public List<PendingReport> peekPending() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(OfflineReportDbHelper.TABLE);
        qb.setStrict(true);

        Map<String, String> projectionMap = new HashMap<>();
        projectionMap.put(OfflineReportDbHelper.COL_ID, OfflineReportDbHelper.COL_ID);
        projectionMap.put(OfflineReportDbHelper.COL_PAYLOAD, OfflineReportDbHelper.COL_PAYLOAD);
        qb.setProjectionMap(projectionMap);

        // Explicit projection: only the two columns the retry loop needs.
        String[] projection = {
                OfflineReportDbHelper.COL_ID,
                OfflineReportDbHelper.COL_PAYLOAD
        };
        // Row-level predicate: skip rows past their retention window.
        String selection = OfflineReportDbHelper.COL_CREATED_AT + " >= ?";
        String[] selectionArgs = {
                String.valueOf(System.currentTimeMillis() - EXPIRY_MS)
        };

        List<PendingReport> pending = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = qb.query(
                db,
                projection,
                selection,
                selectionArgs,
                /* groupBy */ null,
                /* having */ null,
                /* orderBy */ OfflineReportDbHelper.COL_CREATED_AT + " ASC",
                /* limit */ String.valueOf(MAX_FETCH))) {
            int idIndex = cursor.getColumnIndexOrThrow(OfflineReportDbHelper.COL_ID);
            int payloadIndex = cursor.getColumnIndexOrThrow(OfflineReportDbHelper.COL_PAYLOAD);
            while (cursor.moveToNext()) {
                pending.add(new PendingReport(
                        cursor.getLong(idIndex),
                        cursor.getString(payloadIndex)));
            }
        }
        return pending;
    }

    public void delete(long id) {
        helper.getWritableDatabase().delete(
                OfflineReportDbHelper.TABLE,
                OfflineReportDbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /** Deletes rows older than the retention window; returns rows removed. */
    public int purgeExpired() {
        return helper.getWritableDatabase().delete(
                OfflineReportDbHelper.TABLE,
                OfflineReportDbHelper.COL_CREATED_AT + " < ?",
                new String[]{String.valueOf(System.currentTimeMillis() - EXPIRY_MS)});
    }

    public void clearAll() {
        helper.getWritableDatabase().delete(OfflineReportDbHelper.TABLE, null, null);
    }
}

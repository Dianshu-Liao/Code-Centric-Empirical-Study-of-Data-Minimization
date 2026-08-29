package com.example.diaryapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DiaryRepository {
    private static final String[] ENTRY_PROJECTION = new String[]{
            DiaryDbHelper.COL_ID,
            DiaryDbHelper.COL_ENTRY_DATE,
            DiaryDbHelper.COL_MOOD_TAG,
            DiaryDbHelper.COL_CONTENT,
            DiaryDbHelper.COL_UPDATED_AT
    };

    private final DiaryDbHelper dbHelper;
    private final Map<String, String> projectionMap;

    public DiaryRepository(Context context) {
        this.dbHelper = new DiaryDbHelper(context.getApplicationContext());
        this.projectionMap = new HashMap<>();
        projectionMap.put(DiaryDbHelper.COL_ID, DiaryDbHelper.COL_ID);
        projectionMap.put(DiaryDbHelper.COL_ENTRY_DATE, DiaryDbHelper.COL_ENTRY_DATE);
        projectionMap.put(DiaryDbHelper.COL_MOOD_TAG, DiaryDbHelper.COL_MOOD_TAG);
        projectionMap.put(DiaryDbHelper.COL_CONTENT, DiaryDbHelper.COL_CONTENT);
        projectionMap.put(DiaryDbHelper.COL_UPDATED_AT, DiaryDbHelper.COL_UPDATED_AT);
    }

    public List<DiaryEntry> getRecentEntries(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 365));
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(DiaryDbHelper.TABLE_ENTRIES);
        queryBuilder.setProjectionMap(projectionMap);
        queryBuilder.setStrict(true);

        Cursor cursor = queryBuilder.query(
                db,
                ENTRY_PROJECTION,
                null,
                null,
                null,
                null,
                DiaryDbHelper.COL_ENTRY_DATE + " DESC",
                String.valueOf(safeLimit)
        );

        List<DiaryEntry> entries = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                entries.add(cursorToEntry(cursor));
            }
        } finally {
            cursor.close();
        }
        return entries;
    }

    public DiaryEntry getEntryById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(DiaryDbHelper.TABLE_ENTRIES);
        queryBuilder.setProjectionMap(projectionMap);
        queryBuilder.setStrict(true);

        Cursor cursor = queryBuilder.query(
                db,
                ENTRY_PROJECTION,
                DiaryDbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null,
                "1"
        );

        try {
            if (cursor.moveToFirst()) {
                return cursorToEntry(cursor);
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    public long insertEntry(String entryDate, String moodTag, String content) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DiaryDbHelper.COL_ENTRY_DATE, entryDate);
        values.put(DiaryDbHelper.COL_MOOD_TAG, normalizeMood(moodTag));
        values.put(DiaryDbHelper.COL_CONTENT, content);
        values.put(DiaryDbHelper.COL_UPDATED_AT, System.currentTimeMillis());
        return db.insert(DiaryDbHelper.TABLE_ENTRIES, null, values);
    }

    public int updateEntry(long id, String entryDate, String moodTag, String content) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DiaryDbHelper.COL_ENTRY_DATE, entryDate);
        values.put(DiaryDbHelper.COL_MOOD_TAG, normalizeMood(moodTag));
        values.put(DiaryDbHelper.COL_CONTENT, content);
        values.put(DiaryDbHelper.COL_UPDATED_AT, System.currentTimeMillis());
        return db.update(
                DiaryDbHelper.TABLE_ENTRIES,
                values,
                DiaryDbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public int deleteEntry(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                DiaryDbHelper.TABLE_ENTRIES,
                DiaryDbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    private DiaryEntry cursorToEntry(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(DiaryDbHelper.COL_ID));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(DiaryDbHelper.COL_ENTRY_DATE));
        String mood = cursor.getString(cursor.getColumnIndexOrThrow(DiaryDbHelper.COL_MOOD_TAG));
        String content = cursor.getString(cursor.getColumnIndexOrThrow(DiaryDbHelper.COL_CONTENT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(DiaryDbHelper.COL_UPDATED_AT));
        return new DiaryEntry(id, date, mood, content, updatedAt);
    }

    private String normalizeMood(String moodTag) {
        if (moodTag == null) {
            return null;
        }
        String trimmed = moodTag.trim();
        return trimmed.isEmpty() || "None".equals(trimmed) ? null : trimmed;
    }
}

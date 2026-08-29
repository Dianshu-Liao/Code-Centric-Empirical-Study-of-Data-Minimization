package com.diary.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DiaryDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "diary.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_ENTRIES = "entries";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_CONTENT = "content";
    public static final String COLUMN_MOOD = "mood";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_UPDATED_AT = "updated_at";

    private static final String CREATE_TABLE_ENTRIES =
            "CREATE TABLE " + TABLE_ENTRIES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_TITLE + " TEXT NOT NULL, " +
                    COLUMN_CONTENT + " TEXT NOT NULL, " +
                    COLUMN_MOOD + " TEXT, " +
                    COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                    COLUMN_UPDATED_AT + " INTEGER NOT NULL)";

    public DiaryDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_ENTRIES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        onCreate(db);
    }

    public long insertEntry(DiaryEntry entry) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, entry.getTitle());
        values.put(COLUMN_CONTENT, entry.getContent());
        values.put(COLUMN_MOOD, entry.getMood());
        values.put(COLUMN_CREATED_AT, entry.getCreatedAt());
        values.put(COLUMN_UPDATED_AT, entry.getUpdatedAt());
        long id = db.insert(TABLE_ENTRIES, null, values);
        db.close();
        return id;
    }

    public int updateEntry(DiaryEntry entry) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, entry.getTitle());
        values.put(COLUMN_CONTENT, entry.getContent());
        values.put(COLUMN_MOOD, entry.getMood());
        values.put(COLUMN_UPDATED_AT, System.currentTimeMillis());
        int rows = db.update(TABLE_ENTRIES, values,
                COLUMN_ID + " = ?", new String[]{String.valueOf(entry.getId())});
        db.close();
        return rows;
    }

    public int deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_ENTRIES,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }

    public DiaryEntry getEntry(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ENTRIES, null,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);
        DiaryEntry entry = null;
        if (cursor != null && cursor.moveToFirst()) {
            entry = cursorToEntry(cursor);
            cursor.close();
        }
        db.close();
        return entry;
    }

    public List<DiaryEntry> getAllEntries() {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ENTRIES, null, null, null,
                null, null, COLUMN_CREATED_AT + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                entries.add(cursorToEntry(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        db.close();
        return entries;
    }

    public List<DiaryEntry> searchEntries(String query) {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String searchQuery = "%" + query + "%";
        Cursor cursor = db.query(TABLE_ENTRIES, null,
                COLUMN_TITLE + " LIKE ? OR " + COLUMN_CONTENT + " LIKE ?",
                new String[]{searchQuery, searchQuery},
                null, null, COLUMN_CREATED_AT + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                entries.add(cursorToEntry(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        db.close();
        return entries;
    }

    public List<DiaryEntry> getEntriesByMood(String mood) {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ENTRIES, null,
                COLUMN_MOOD + " = ?", new String[]{mood},
                null, null, COLUMN_CREATED_AT + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                entries.add(cursorToEntry(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        db.close();
        return entries;
    }

    private DiaryEntry cursorToEntry(Cursor cursor) {
        return new DiaryEntry(
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MOOD)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT))
        );
    }
}

package com.example.diaryapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DiaryDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "diary.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_NAME = "entries";
    private static final String COL_ID = "_id";
    private static final String COL_CONTENT = "content";
    private static final String COL_MOOD = "mood";
    private static final String COL_CREATED_AT = "created_at";

    public DiaryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createSql = "CREATE TABLE " + TABLE_NAME + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CONTENT + " TEXT NOT NULL, "
                + COL_MOOD + " TEXT, "
                + COL_CREATED_AT + " INTEGER NOT NULL"
                + ")";
        db.execSQL(createSql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    public long insertEntry(DiaryEntry entry) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CONTENT, entry.getContent());
        values.put(COL_MOOD, entry.getMood());
        values.put(COL_CREATED_AT, entry.getCreatedAt());
        return db.insert(TABLE_NAME, null, values);
    }

    public List<DiaryEntry> getAllEntries() {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String orderBy = COL_CREATED_AT + " DESC, " + COL_ID + " DESC";

        try (Cursor cursor = db.query(TABLE_NAME, null, null, null, null, null, orderBy)) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                String content = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTENT));
                String mood = cursor.getString(cursor.getColumnIndexOrThrow(COL_MOOD));
                long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
                entries.add(new DiaryEntry(id, content, mood, createdAt));
            }
        }

        return entries;
    }

    public boolean deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_NAME, COL_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }
}

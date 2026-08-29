package com.example.diaryapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 1;
    private static final String DATABASE_NAME = "DiaryDB";
    private static final String TABLE_ENTRIES = "entries";

    private static final String KEY_ID = "id";
    private static final String KEY_DATE = "date";
    private static final String KEY_CONTENT = "content";
    private static final String KEY_MOOD = "mood";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_ENTRIES_TABLE = "CREATE TABLE " + TABLE_ENTRIES + "("
                + KEY_ID + " INTEGER PRIMARY KEY,"
                + KEY_DATE + " TEXT,"
                + KEY_CONTENT + " TEXT,"
                + KEY_MOOD + " TEXT" + ")";
        db.execSQL(CREATE_ENTRIES_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        onCreate(db);
    }

    void addEntry(DiaryEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(KEY_DATE, entry.getDate());
        values.put(KEY_CONTENT, entry.getContent());
        values.put(KEY_MOOD, entry.getMood());

        db.insert(TABLE_ENTRIES, null, values);
        db.close();
    }

    public List<DiaryEntry> getAllEntries() {
        List<DiaryEntry> entryList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_ENTRIES + " ORDER BY " + KEY_ID + " DESC";

        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                DiaryEntry entry = new DiaryEntry();
                entry.setId(Integer.parseInt(cursor.getString(0)));
                entry.setDate(cursor.getString(1));
                entry.setContent(cursor.getString(2));
                entry.setMood(cursor.getString(3));
                entryList.add(entry);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return entryList;
    }

    public int updateEntry(DiaryEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(KEY_DATE, entry.getDate());
        values.put(KEY_CONTENT, entry.getContent());
        values.put(KEY_MOOD, entry.getMood());

        int result = db.update(TABLE_ENTRIES, values, KEY_ID + " = ?",
                new String[]{String.valueOf(entry.getId())});
        db.close();
        return result;
    }

    public void deleteEntry(DiaryEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ENTRIES, KEY_ID + " = ?",
                new String[]{String.valueOf(entry.getId())});
        db.close();
    }
}

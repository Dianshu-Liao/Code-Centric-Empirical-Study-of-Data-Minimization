package com.example.diary;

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

    public static final String TABLE = "entries";
    public static final String COL_ID = "_id";
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_TEXT = "text";
    public static final String COL_MOOD = "mood";

    public DiaryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CREATED_AT + " INTEGER NOT NULL, "
                + COL_TEXT + " TEXT NOT NULL, "
                + COL_MOOD + " TEXT"
                + ")");
        db.execSQL("CREATE INDEX idx_entries_created_at ON " + TABLE + " (" + COL_CREATED_AT + " DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long insertEntry(long createdAt, String text, String mood) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CREATED_AT, createdAt);
        cv.put(COL_TEXT, text);
        if (mood != null) cv.put(COL_MOOD, mood);
        return db.insert(TABLE, null, cv);
    }

    public boolean updateEntry(long id, String text, String mood) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TEXT, text);
        if (mood == null) {
            cv.putNull(COL_MOOD);
        } else {
            cv.put(COL_MOOD, mood);
        }
        int rows = db.update(TABLE, cv, COL_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE, COL_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public DiaryEntry getEntry(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE,
                new String[]{COL_ID, COL_CREATED_AT, COL_TEXT, COL_MOOD},
                COL_ID + "=?",
                new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
            return null;
        }
    }

    public List<DiaryEntry> getAllEntries() {
        SQLiteDatabase db = getReadableDatabase();
        List<DiaryEntry> out = new ArrayList<>();
        try (Cursor c = db.query(TABLE,
                new String[]{COL_ID, COL_CREATED_AT, COL_TEXT, COL_MOOD},
                null, null, null, null,
                COL_CREATED_AT + " DESC")) {
            while (c.moveToNext()) {
                out.add(fromCursor(c));
            }
        }
        return out;
    }

    private DiaryEntry fromCursor(Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow(COL_ID));
        long createdAt = c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT));
        String text = c.getString(c.getColumnIndexOrThrow(COL_TEXT));
        String mood = c.isNull(c.getColumnIndexOrThrow(COL_MOOD)) ? null : c.getString(c.getColumnIndexOrThrow(COL_MOOD));
        return new DiaryEntry(id, createdAt, text, mood);
    }
}

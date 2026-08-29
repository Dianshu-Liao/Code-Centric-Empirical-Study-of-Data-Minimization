package com.example.diaryapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DiaryDbHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "diary.db";
    public static final int DATABASE_VERSION = 1;

    public static final String TABLE_ENTRIES = "entries";
    public static final String COL_ID = "_id";
    public static final String COL_ENTRY_DATE = "entry_date";
    public static final String COL_MOOD_TAG = "mood_tag";
    public static final String COL_CONTENT = "content";
    public static final String COL_UPDATED_AT = "updated_at";

    public DiaryDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_ENTRIES + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ENTRY_DATE + " TEXT NOT NULL, "
                + COL_MOOD_TAG + " TEXT, "
                + COL_CONTENT + " TEXT NOT NULL, "
                + COL_UPDATED_AT + " INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX idx_entries_date ON " + TABLE_ENTRIES + "(" + COL_ENTRY_DATE + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        onCreate(db);
    }
}

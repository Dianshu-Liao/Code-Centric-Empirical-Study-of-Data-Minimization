package com.example.localnotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class NotesDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "notes";
    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";
    public static final String COL_BODY = "body";
    public static final String COL_UPDATED_AT = "updated_at";

    public NotesDbHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL DEFAULT '', "
                + COL_BODY + " TEXT NOT NULL DEFAULT '', "
                + COL_UPDATED_AT + " INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX idx_notes_updated_at ON " + TABLE + "(" + COL_UPDATED_AT + " DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Lightweight app: no migrations yet.
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long insertNote(String title, String body) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title == null ? "" : title);
        cv.put(COL_BODY, body == null ? "" : body);
        cv.put(COL_UPDATED_AT, System.currentTimeMillis());
        return db.insert(TABLE, null, cv);
    }

    public boolean updateNote(long id, String title, String body) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title == null ? "" : title);
        cv.put(COL_BODY, body == null ? "" : body);
        cv.put(COL_UPDATED_AT, System.currentTimeMillis());
        int rows = db.update(TABLE, cv, COL_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public void deleteNote(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void deleteAllNotes() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, null, null);
    }

    @Nullable
    public Note getNote(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE,
                new String[]{COL_ID, COL_TITLE, COL_BODY, COL_UPDATED_AT},
                COL_ID + "=?",
                new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return new Note(
                        c.getLong(0),
                        c.getString(1),
                        c.getString(2),
                        c.getLong(3)
                );
            }
        }
        return null;
    }

    public List<Note> getAllNotes() {
        SQLiteDatabase db = getReadableDatabase();
        List<Note> out = new ArrayList<>();
        try (Cursor c = db.query(TABLE,
                new String[]{COL_ID, COL_TITLE, COL_BODY, COL_UPDATED_AT},
                null, null, null, null,
                COL_UPDATED_AT + " DESC")) {
            while (c.moveToNext()) {
                out.add(new Note(
                        c.getLong(0),
                        c.getString(1),
                        c.getString(2),
                        c.getLong(3)
                ));
            }
        }
        return out;
    }
}

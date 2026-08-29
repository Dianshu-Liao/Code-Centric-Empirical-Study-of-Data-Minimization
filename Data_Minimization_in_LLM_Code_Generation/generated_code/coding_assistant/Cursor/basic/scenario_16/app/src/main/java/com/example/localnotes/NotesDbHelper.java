package com.example.localnotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class NotesDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_NOTES = "notes";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_CONTENT = "content";
    private static final String COL_UPDATED_AT = "updated_at";

    public NotesDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITLE + " TEXT NOT NULL, " +
                COL_CONTENT + " TEXT NOT NULL, " +
                COL_UPDATED_AT + " INTEGER NOT NULL" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    public long insertNote(String title, String content) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, title);
        values.put(COL_CONTENT, content);
        values.put(COL_UPDATED_AT, System.currentTimeMillis());
        return db.insert(TABLE_NOTES, null, values);
    }

    public int updateNote(long id, String title, String content) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, title);
        values.put(COL_CONTENT, content);
        values.put(COL_UPDATED_AT, System.currentTimeMillis());
        return db.update(TABLE_NOTES, values, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public int deleteNote(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_NOTES, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public Note getNoteById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_NOTES, null, COL_ID + "=?", new String[]{String.valueOf(id)}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return readNote(c);
            }
        }
        return null;
    }

    public List<Note> getAllNotes(boolean newestFirst) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String orderBy = COL_UPDATED_AT + (newestFirst ? " DESC" : " ASC");
        try (Cursor c = db.query(TABLE_NOTES, null, null, null, null, null, orderBy)) {
            while (c != null && c.moveToNext()) {
                notes.add(readNote(c));
            }
        }
        return notes;
    }

    private Note readNote(Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow(COL_ID));
        String title = c.getString(c.getColumnIndexOrThrow(COL_TITLE));
        String content = c.getString(c.getColumnIndexOrThrow(COL_CONTENT));
        long updatedAt = c.getLong(c.getColumnIndexOrThrow(COL_UPDATED_AT));
        return new Note(id, title, content, updatedAt);
    }
}

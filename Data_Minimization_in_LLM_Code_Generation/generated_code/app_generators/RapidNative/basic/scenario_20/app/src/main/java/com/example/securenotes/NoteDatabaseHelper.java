package com.example.securenotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite helper that stores only ciphertext — never plaintext.
 */
public final class NoteDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "secure_notes.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_NOTES = "notes";
    private static final String COL_ID = "id";
    private static final String COL_ENCRYPTED_CONTENT = "encrypted_content";
    private static final String COL_CREATED_AT = "created_at";

    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_NOTES + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_ENCRYPTED_CONTENT + " TEXT NOT NULL, "
                    + COL_CREATED_AT + " INTEGER NOT NULL DEFAULT (strftime('%s','now') * 1000)"
                    + ");";

    public NoteDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    /**
     * Inserts an already-encrypted note and returns its row ID.
     */
    public long insert(String encryptedContent) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ENCRYPTED_CONTENT, encryptedContent);
        values.put(COL_CREATED_AT, System.currentTimeMillis());
        return db.insert(TABLE_NOTES, null, values);
    }

    /**
     * Updates the encrypted content of an existing note.
     */
    public int update(long id, String newEncryptedContent) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ENCRYPTED_CONTENT, newEncryptedContent);
        return db.update(TABLE_NOTES, values, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Deletes a note by ID.
     */
    public int delete(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_NOTES, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Returns all notes ordered by newest first.
     */
    public List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTES, null, null, null, null, null,
                COL_CREATED_AT + " DESC");

        while (cursor.moveToNext()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
            String content = cursor.getString(cursor.getColumnIndexOrThrow(COL_ENCRYPTED_CONTENT));
            long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
            notes.add(new Note(id, content, createdAt));
        }
        cursor.close();
        return notes;
    }

    /**
     * Retrieves a single note by ID, or null if not found.
     */
    public Note getNoteById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTES, null,
                COL_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);

        Note note = null;
        if (cursor.moveToFirst()) {
            String content = cursor.getString(cursor.getColumnIndexOrThrow(COL_ENCRYPTED_CONTENT));
            long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
            note = new Note(id, content, createdAt);
        }
        cursor.close();
        return note;
    }
}

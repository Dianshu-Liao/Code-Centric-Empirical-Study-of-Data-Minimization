package com.example.securenotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.securenotes.crypto.CryptoManager;
import com.example.securenotes.crypto.EncryptedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridges the encrypted SQLite store and the rest of the app. Every write
 * encrypts the content before persisting, and every read decrypts it back
 * using the Keystore-backed master key.
 */
public final class NotesRepository {

    private final NotesDbHelper dbHelper;
    private final CryptoManager cryptoManager;

    public NotesRepository(Context context) {
        this.dbHelper = new NotesDbHelper(context.getApplicationContext());
        this.cryptoManager = new CryptoManager();
    }

    /** Inserts a new encrypted note and returns its generated id. */
    public long insert(String title, String plainContent) throws Exception {
        EncryptedData encrypted = cryptoManager.encrypt(plainContent);

        ContentValues values = new ContentValues();
        values.put(NotesDbHelper.COL_TITLE, title);
        values.put(NotesDbHelper.COL_CIPHERTEXT, encrypted.getCipherText());
        values.put(NotesDbHelper.COL_IV, encrypted.getIv());
        values.put(NotesDbHelper.COL_UPDATED_AT, System.currentTimeMillis());

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.insert(NotesDbHelper.TABLE_NOTES, null, values);
    }

    /** Re-encrypts and updates an existing note. */
    public void update(long id, String title, String plainContent) throws Exception {
        EncryptedData encrypted = cryptoManager.encrypt(plainContent);

        ContentValues values = new ContentValues();
        values.put(NotesDbHelper.COL_TITLE, title);
        values.put(NotesDbHelper.COL_CIPHERTEXT, encrypted.getCipherText());
        values.put(NotesDbHelper.COL_IV, encrypted.getIv());
        values.put(NotesDbHelper.COL_UPDATED_AT, System.currentTimeMillis());

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.update(NotesDbHelper.TABLE_NOTES, values,
                NotesDbHelper.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(NotesDbHelper.TABLE_NOTES,
                NotesDbHelper.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Loads a single fully decrypted note, or null if it does not exist. */
    public Note getById(long id) throws Exception {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                NotesDbHelper.TABLE_NOTES,
                null,
                NotesDbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null);

        Note note = null;
        try {
            if (cursor.moveToFirst()) {
                note = fromCursor(cursor);
            }
        } finally {
            cursor.close();
        }
        return note;
    }

    /** Loads all notes (decrypted) ordered by most recently updated first. */
    public List<Note> getAll() throws Exception {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                NotesDbHelper.TABLE_NOTES,
                null, null, null, null, null,
                NotesDbHelper.COL_UPDATED_AT + " DESC");

        try {
            while (cursor.moveToNext()) {
                notes.add(fromCursor(cursor));
            }
        } finally {
            cursor.close();
        }
        return notes;
    }

    private Note fromCursor(Cursor cursor) throws Exception {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(NotesDbHelper.COL_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(NotesDbHelper.COL_TITLE));
        String cipherText = cursor.getString(cursor.getColumnIndexOrThrow(NotesDbHelper.COL_CIPHERTEXT));
        String iv = cursor.getString(cursor.getColumnIndexOrThrow(NotesDbHelper.COL_IV));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(NotesDbHelper.COL_UPDATED_AT));

        String plainContent = cryptoManager.decrypt(new EncryptedData(cipherText, iv));
        return new Note(id, title, plainContent, updatedAt);
    }
}

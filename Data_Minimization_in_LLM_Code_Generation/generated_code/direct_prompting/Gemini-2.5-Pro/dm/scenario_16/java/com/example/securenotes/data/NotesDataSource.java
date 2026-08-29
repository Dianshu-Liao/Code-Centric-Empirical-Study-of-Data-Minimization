package com.example.securenotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Pair;

import com.example.securenotes.security.CryptoManager;

import java.util.ArrayList;
import java.util.List;

public class NotesDataSource {

    private final NoteDbHelper dbHelper;
    private final CryptoManager cryptoManager;

    public NotesDataSource(Context context) {
        dbHelper = new NoteDbHelper(context);
        cryptoManager = new CryptoManager();
    }

    public void createNote(String title, String content) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteContract.NoteEntry.COLUMN_TITLE, title);

        Pair<byte[], byte[]> encryptedData = cryptoManager.encrypt(content);
        if (encryptedData != null) {
            values.put(NoteContract.NoteEntry.COLUMN_ENCRYPTED_CONTENT, encryptedData.first); // ciphertext
            values.put(NoteContract.NoteEntry.COLUMN_IV, encryptedData.second); // iv
        }

        db.insert(NoteContract.NoteEntry.TABLE_NAME, null, values);
        db.close();
    }

    public Note getNote(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Data minimization: Specify exact columns needed.
        String[] projection = {
                NoteContract.NoteEntry._ID,
                NoteContract.NoteEntry.COLUMN_TITLE,
                NoteContract.NoteEntry.COLUMN_ENCRYPTED_CONTENT,
                NoteContract.NoteEntry.COLUMN_IV
        };

        // Data minimization: Use a WHERE clause to retrieve only a single row.
        String selection = NoteContract.NoteEntry._ID + " = ?";
        String[] selectionArgs = {String.valueOf(id)};

        Cursor cursor = db.query(
                NoteContract.NoteEntry.TABLE_NAME,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        Note note = null;
        if (cursor.moveToFirst()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteContract.NoteEntry.COLUMN_TITLE));
            byte[] encryptedContent = cursor.getBlob(cursor.getColumnIndexOrThrow(NoteContract.NoteEntry.COLUMN_ENCRYPTED_CONTENT));
            byte[] iv = cursor.getBlob(cursor.getColumnIndexOrThrow(NoteContract.NoteEntry.COLUMN_IV));

            String decryptedContent = cryptoManager.decrypt(encryptedContent, iv);
            note = new Note(id, title, decryptedContent);
        }
        cursor.close();
        db.close();
        return note;
    }

    public List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Data minimization: Only retrieve columns needed for the list view (ID and title).
        // The sensitive note content is not read from the database.
        String[] projection = {
                NoteContract.NoteEntry._ID,
                NoteContract.NoteEntry.COLUMN_TITLE
        };

        Cursor cursor = db.query(
                NoteContract.NoteEntry.TABLE_NAME,
                projection,
                null,
                null,
                null,
                null,
                null
        );

        while (cursor.moveToNext()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(NoteContract.NoteEntry._ID));
            String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteContract.NoteEntry.COLUMN_TITLE));
            // Content is left null as it's not needed for the list.
            notes.add(new Note(id, title, null));
        }
        cursor.close();
        db.close();
        return notes;
    }

    public void updateNote(Note note) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteContract.NoteEntry.COLUMN_TITLE, note.getTitle());

        Pair<byte[], byte[]> encryptedData = cryptoManager.encrypt(note.getContent());
        if (encryptedData != null) {
            values.put(NoteContract.NoteEntry.COLUMN_ENCRYPTED_CONTENT, encryptedData.first);
            values.put(NoteContract.NoteEntry.COLUMN_IV, encryptedData.second);
        }

        String selection = NoteContract.NoteEntry._ID + " = ?";
        String[] selectionArgs = {String.valueOf(note.getId())};

        db.update(NoteContract.NoteEntry.TABLE_NAME, values, selection, selectionArgs);
        db.close();
    }

    public void deleteNote(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String selection = NoteContract.NoteEntry._ID + " = ?";
        String[] selectionArgs = {String.valueOf(id)};
        db.delete(NoteContract.NoteEntry.TABLE_NAME, selection, selectionArgs);
        db.close();
    }
}

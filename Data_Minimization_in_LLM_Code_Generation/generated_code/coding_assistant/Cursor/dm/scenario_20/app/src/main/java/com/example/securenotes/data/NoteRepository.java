package com.example.securenotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.securenotes.model.EncryptedNote;

import java.util.HashMap;
import java.util.Map;

public class NoteRepository {
    private static final long DEFAULT_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L;

    private static final String[] NOTE_PROJECTION = new String[]{
            NoteDbHelper.NotesTable.COL_ID,
            NoteDbHelper.NotesTable.COL_IV,
            NoteDbHelper.NotesTable.COL_CIPHERTEXT,
            NoteDbHelper.NotesTable.COL_CREATED_AT,
            NoteDbHelper.NotesTable.COL_EXPIRES_AT
    };

    private final NoteDbHelper dbHelper;

    public NoteRepository(Context context) {
        this.dbHelper = new NoteDbHelper(context.getApplicationContext());
    }

    public long saveEncryptedNote(byte[] iv, byte[] ciphertext, long nowEpochMs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.NotesTable.COL_IV, iv);
        values.put(NoteDbHelper.NotesTable.COL_CIPHERTEXT, ciphertext);
        values.put(NoteDbHelper.NotesTable.COL_CREATED_AT, nowEpochMs);
        values.put(NoteDbHelper.NotesTable.COL_EXPIRES_AT, nowEpochMs + DEFAULT_RETENTION_MS);
        return db.insertOrThrow(NoteDbHelper.NotesTable.TABLE, null, values);
    }

    public EncryptedNote getActiveNoteById(long noteId, long nowEpochMs) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(NoteDbHelper.NotesTable.TABLE);
        builder.setProjectionMap(buildProjectionMap());
        builder.setStrict(true);

        String selection = NoteDbHelper.NotesTable.COL_ID + "=? AND " +
                NoteDbHelper.NotesTable.COL_EXPIRES_AT + ">?";
        String[] selectionArgs = new String[]{String.valueOf(noteId), String.valueOf(nowEpochMs)};
        String sortOrder = NoteDbHelper.NotesTable.COL_ID + " DESC LIMIT 1";
        Cursor cursor = builder.query(db, NOTE_PROJECTION, selection, selectionArgs, null, null, sortOrder);
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }

            long id = cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.NotesTable.COL_ID));
            byte[] iv = cursor.getBlob(cursor.getColumnIndexOrThrow(NoteDbHelper.NotesTable.COL_IV));
            byte[] ciphertext = cursor.getBlob(cursor.getColumnIndexOrThrow(NoteDbHelper.NotesTable.COL_CIPHERTEXT));
            long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.NotesTable.COL_CREATED_AT));
            long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.NotesTable.COL_EXPIRES_AT));
            return new EncryptedNote(id, iv, ciphertext, createdAt, expiresAt);
        } finally {
            cursor.close();
        }
    }

    public int deleteExpired(long nowEpochMs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                NoteDbHelper.NotesTable.TABLE,
                NoteDbHelper.NotesTable.COL_EXPIRES_AT + "<=?",
                new String[]{String.valueOf(nowEpochMs)}
        );
    }

    public int deleteById(long noteId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                NoteDbHelper.NotesTable.TABLE,
                NoteDbHelper.NotesTable.COL_ID + "=?",
                new String[]{String.valueOf(noteId)}
        );
    }

    private Map<String, String> buildProjectionMap() {
        Map<String, String> projectionMap = new HashMap<>();
        projectionMap.put(NoteDbHelper.NotesTable.COL_ID, NoteDbHelper.NotesTable.COL_ID);
        projectionMap.put(NoteDbHelper.NotesTable.COL_IV, NoteDbHelper.NotesTable.COL_IV);
        projectionMap.put(NoteDbHelper.NotesTable.COL_CIPHERTEXT, NoteDbHelper.NotesTable.COL_CIPHERTEXT);
        projectionMap.put(NoteDbHelper.NotesTable.COL_CREATED_AT, NoteDbHelper.NotesTable.COL_CREATED_AT);
        projectionMap.put(NoteDbHelper.NotesTable.COL_EXPIRES_AT, NoteDbHelper.NotesTable.COL_EXPIRES_AT);
        return projectionMap;
    }
}

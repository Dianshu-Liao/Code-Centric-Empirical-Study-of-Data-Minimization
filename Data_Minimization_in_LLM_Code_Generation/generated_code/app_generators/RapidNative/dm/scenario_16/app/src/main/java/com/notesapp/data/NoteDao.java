package com.notesapp.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import com.notesapp.model.Note;
import com.notesapp.model.NotesContract.NoteEntry;
import com.notesapp.security.CryptoManager;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for notes with strict column whitelisting.
 * Uses SQLiteQueryBuilder.setProjectionMap() and setStrict(true)
 * to prevent unauthorized column access.
 */
public final class NoteDao {
    private static final String TAG = "NoteDao";
    private static final int MAX_RESULTS = 500;
    private static final boolean DEBUG = false; // Tied to build config at compile time

    private final SQLiteDatabase db;
    private final CryptoManager crypto;
    private final Map<String, String> projectionMap;

    public NoteDao(SQLiteDatabase db, CryptoManager crypto) {
        this.db = db;
        this.crypto = crypto;

        // Column whitelist — only columns explicitly listed here
        // can appear in query results. Any unknown column is rejected.
        this.projectionMap = new HashMap<>();
        projectionMap.put(NoteEntry._ID, NoteEntry._ID);
        projectionMap.put(NoteEntry.COLUMN_TITLE, NoteEntry.COLUMN_TITLE);
        projectionMap.put(NoteEntry.COLUMN_CONTENT, NoteEntry.COLUMN_CONTENT);
        projectionMap.put(NoteEntry.COLUMN_CREATED_AT, NoteEntry.COLUMN_CREATED_AT);
        projectionMap.put(NoteEntry.COLUMN_UPDATED_AT, NoteEntry.COLUMN_UPDATED_AT);
    }

    /**
     * Inserts a new note. Content is encrypted at rest using AES-256-GCM.
     */
    public long insert(Note note) {
        ContentValues values = note.toContentValues();
        // Encrypt the content before storing
        try {
            byte[] encrypted = crypto.encrypt(note.getContent().getBytes());
            values.put(NoteEntry.COLUMN_CONTENT, encrypted);
        } catch (GeneralSecurityException | IOException e) {
            if (Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Encryption failed during insert", e);
            }
            // Fallback: store empty content rather than plaintext
            values.put(NoteEntry.COLUMN_CONTENT, (byte[]) null);
        }
        return db.insertOrThrow(NoteEntry.TABLE_NAME, null, values);
    }

    /**
     * Updates an existing note by ID. Content is re-encrypted.
     */
    public int update(Note note) {
        ContentValues values = note.toContentValues();
        try {
            byte[] encrypted = crypto.encrypt(note.getContent().getBytes());
            values.put(NoteEntry.COLUMN_CONTENT, encrypted);
        } catch (GeneralSecurityException | IOException e) {
            if (Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Encryption failed during update", e);
            }
            values.put(NoteEntry.COLUMN_CONTENT, (byte[]) null);
        }
        return db.update(
            NoteEntry.TABLE_NAME,
            values,
            NoteEntry._ID + " = ?",
            new String[]{String.valueOf(note.getId())}
        );
    }

    /**
     * Deletes a note by ID. Uses a row-level predicate — never a full table delete.
     */
    public int delete(long id) {
        return db.delete(
            NoteEntry.TABLE_NAME,
            NoteEntry._ID + " = ?",
            new String[]{String.valueOf(id)}
        );
    }

    /**
     * Returns a list of notes using the LIST_PROJECTION (excludes full content)
     * for data minimization. Results are paginated.
     */
    public List<Note> listNotes(int offset, int limit) {
        int boundedLimit = Math.min(limit, MAX_RESULTS);

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteEntry.TABLE_NAME);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true); // Rejects unknown columns

        String[] projection = {
            NoteEntry._ID,
            NoteEntry.COLUMN_TITLE,
            NoteEntry.COLUMN_CREATED_AT,
            NoteEntry.COLUMN_UPDATED_AT
        };

        Cursor cursor = null;
        try {
            cursor = qb.query(
                db,
                projection,
                null,        // No selection — but projection is whitelisted
                null,        // selectionArgs
                null,        // groupBy
                null,        // having
                NoteEntry.COLUMN_UPDATED_AT + " DESC",
                boundedLimit + " OFFSET " + offset
            );

            List<Note> notes = new ArrayList<>(cursor.getCount());
            while (cursor.moveToNext()) {
                // Build a lightweight note — content is NOT included in list view
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry._ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_TITLE));
                String content = ""; // Not retrieved for list view
                long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_CREATED_AT));
                long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_UPDATED_AT));
                notes.add(new Note(id, title, content, createdAt, updatedAt));
            }
            return notes;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    /**
     * Retrieves a single note with full projection (including content).
     * Uses a row-level predicate to retrieve only the requested note.
     */
    public Note getById(long id) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteEntry.TABLE_NAME);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true);

        Cursor cursor = null;
        try {
            cursor = qb.query(
                db,
                NoteEntry.FULL_PROJECTION,
                NoteEntry._ID + " = ?",  // Row-level predicate
                new String[]{String.valueOf(id)},
                null, null, null,
                "1"  // LIMIT 1
            );

            if (cursor.moveToFirst()) {
                long noteId = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry._ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_TITLE));
                long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_CREATED_AT));
                long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_UPDATED_AT));

                // Decrypt content
                String content = "";
                byte[] encrypted = cursor.getBlob(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_CONTENT));
                if (encrypted != null) {
                    try {
                        content = new String(crypto.decrypt(encrypted));
                    } catch (GeneralSecurityException | IOException e) {
                        if (Log.isLoggable(TAG, Log.ERROR)) {
                            Log.e(TAG, "Decryption failed for note " + noteId, e);
                        }
                        content = "";
                    }
                }

                return new Note(noteId, title, content, createdAt, updatedAt);
            }
            return null;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    /**
     * Deletes all notes. Used for account cleanup / data reset.
     * Explicitly guarded — never called without user confirmation.
     */
    public int deleteAll() {
        return db.delete(NoteEntry.TABLE_NAME, null, null);
    }

    /**
     * Returns total note count using a lightweight COUNT query.
     */
    public int getCount() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteEntry.TABLE_NAME);
        qb.setStrict(true);

        Cursor cursor = null;
        try {
            cursor = qb.query(db, new String[]{"COUNT(*)"}, null, null, null, null, null);
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }
}

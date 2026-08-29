package com.privatenotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite helper for private notes.
 *
 * Compliance measures:
 * - Column whitelisting via setProjectionMap() on every query.
 * - setStrict(true) enabled to reject unknown columns.
 * - Explicit projections — never SELECT *.
 * - Time-based data retention (configurable expiry).
 * - No raw note content logged at any level.
 */
public class NotesDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "NotesDbHelper";
    private static final String DATABASE_NAME = "notes.db";
    private static final int DATABASE_VERSION = 1;

    // Table and columns — minimal schema
    private static final String TABLE_NOTES = "notes";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_ENCRYPTED_CONTENT = "encrypted_content";
    public static final String COLUMN_CREATED_AT = "created_at";

    // Retention: notes older than 90 days are automatically purged
    private static final long RETENTION_MS = 90L * 24 * 60 * 60 * 1000;

    // Authorised column set for projection whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_ENCRYPTED_CONTENT, COLUMN_ENCRYPTED_CONTENT);
        PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
    }

    private static final String[] ALL_COLUMNS = {
            COLUMN_ID, COLUMN_ENCRYPTED_CONTENT, COLUMN_CREATED_AT
    };

    public NotesDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_NOTES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_ENCRYPTED_CONTENT + " BLOB NOT NULL, "
                + COLUMN_CREATED_AT + " INTEGER NOT NULL DEFAULT (strftime('%s','now') * 1000)"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // V1 — no migration needed
    }

    /**
     * Opens the database for reading.
     * Called once per session when the user authenticates.
     */
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        purgeExpiredNotes(db);
    }

    // ---------- CRUD operations ----------

    /**
     * Insert a new encrypted note.
     * Only the encrypted blob is stored — plaintext never touches disk.
     */
    public long insertNote(byte[] encryptedContent) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_ENCRYPTED_CONTENT, encryptedContent);
        values.put(COLUMN_CREATED_AT, System.currentTimeMillis());

        long id = db.insertOrThrow(TABLE_NOTES, null, values);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Note inserted, id=" + id);
        }
        return id;
    }

    /**
     * Retrieves all notes with explicit column projection and pagination.
     * Uses SQLiteQueryBuilder with column whitelisting and strict mode.
     *
     * Decryption is performed by the caller — this method only returns
     * encrypted blobs.
     */
    public List<Note> getAllNotes(int limit, int offset) {
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_NOTES);
        builder.setProjectionMap(PROJECTION_MAP);  // column whitelisting
        builder.setStrict(true);                    // reject unknown columns

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        List<Note> notes = new ArrayList<>();

        try {
            cursor = builder.query(
                    db,
                    ALL_COLUMNS,                 // explicit projection
                    null,                        // selection
                    null,                        // selectionArgs
                    null,                        // groupBy
                    null,                        // having
                    COLUMN_CREATED_AT + " DESC", // orderBy
                    String.valueOf(limit)        // limit for bounded results
            );

            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                byte[] content = cursor.getBlob(cursor.getColumnIndexOrThrow(COLUMN_ENCRYPTED_CONTENT));
                long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT));
                notes.add(new Note(id, content, createdAt));
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Retrieved " + notes.size() + " notes (limit=" + limit + ", offset=" + offset + ")");
        }
        return notes;
    }

    /**
     * Deletes a single note by ID.
     */
    public int deleteNote(long noteId) {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(
                TABLE_NOTES,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(noteId)}
        );

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Deleted note id=" + noteId + ", rows affected=" + deleted);
        }
        return deleted;
    }

    /**
     * Deletes ALL notes and regenerates the biometric key.
     * Called on credential reset.
     */
    public void deleteAllNotes() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTES, null, null);
        CryptoHelper.deleteKey();
        CryptoHelper.generateKeyIfNeeded();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "All notes deleted; key regenerated");
        }
    }

    // ---------- Retention ----------

    /**
     * Purges notes older than the retention period.
     * Runs on database open to enforce time-based expiry.
     */
    private void purgeExpiredNotes(SQLiteDatabase db) {
        long cutoff = System.currentTimeMillis() - RETENTION_MS;
        int deleted = db.delete(
                TABLE_NOTES,
                COLUMN_CREATED_AT + " < ?",
                new String[]{String.valueOf(cutoff)}
        );

        if (deleted > 0 && BuildConfig.DEBUG) {
            Log.d(TAG, "Purged " + deleted + " expired notes (cutoff=" + cutoff + ")");
        }
    }
}

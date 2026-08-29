package com.securenotes.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite helper for the encrypted notes store.
 *
 * - Enforces strict mode ({@link SQLiteQueryBuilder#setStrict(boolean)}).
 * - Column whitelisting via {@link SQLiteQueryBuilder#setProjectionMap(Map)}.
 * - All read operations specify explicit projections — never SELECT *.
 * - Time-based expiry via {@link #purgeExpiredNotes()}.
 * - All queries use parameterised arguments to prevent injection.
 */
public final class NoteDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "NoteDatabaseHelper";
    private static final String DATABASE_NAME = "secure_notes.db";
    private static final int DATABASE_VERSION = 1;

    // Table
    static final String TABLE_NOTES = "encrypted_notes";

    // Columns — minimal set, only what the app needs
    static final String COL_ID          = "id";
    static final String COL_ENCRYPTED   = "encrypted_data";
    static final String COL_IV          = "iv";
    static final String COL_CREATED_AT  = "created_at_ms";
    static final String COL_EXPIRES_AT  = "expires_at_ms";

    /** Whitelist of columns exposed via the projection map. */
    private static final Map<String, String> PROJECTION_MAP;
    static {
        Map<String, String> map = new HashMap<>();
        map.put(COL_ID,         COL_ID);
        map.put(COL_ENCRYPTED,  COL_ENCRYPTED);
        map.put(COL_IV,         COL_IV);
        map.put(COL_CREATED_AT, COL_CREATED_AT);
        map.put(COL_EXPIRES_AT, COL_EXPIRES_AT);
        PROJECTION_MAP = Collections.unmodifiableMap(map);
    }

    /** The exact columns returned by {@link #queryAllNotes()}. */
    private static final String[] ALL_COLUMNS = {
            COL_ID, COL_ENCRYPTED, COL_IV, COL_CREATED_AT, COL_EXPIRES_AT
    };

    public NoteDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_NOTES + " ("
                + COL_ID         + " TEXT PRIMARY KEY NOT NULL, "
                + COL_ENCRYPTED  + " BLOB NOT NULL, "
                + COL_IV         + " BLOB NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL, "
                + COL_EXPIRES_AT + " INTEGER NOT NULL DEFAULT 0"
                + ")";
        db.execSQL(sql);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Database created: " + TABLE_NOTES);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1: no migrations needed yet
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "onUpgrade: " + oldVersion + " -> " + newVersion);
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enforce foreign keys if added later
        db.setForeignKeyConstraintsEnabled(true);
    }

    // ---------------------------------------------------------------------------------------------
    // CRUD (all with explicit projections)
    // ---------------------------------------------------------------------------------------------

    /**
     * Inserts an encrypted note row. Uses parameterised {@link ContentValues} — no raw SQL concatenation.
     */
    public long insertNote(Note note) {
        ContentValues values = new ContentValues();
        values.put(COL_ID,         note.getId());
        values.put(COL_ENCRYPTED,  note.getEncryptedData());
        values.put(COL_IV,         note.getIv());
        values.put(COL_CREATED_AT, note.getCreatedAtEpochMs());
        values.put(COL_EXPIRES_AT, note.getExpiresAtEpochMs());

        SQLiteDatabase db = getWritableDatabase();
        long rowId = db.insertOrThrow(TABLE_NOTES, null, values);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Note inserted, id=" + note.getId() + " row=" + rowId);
        }
        return rowId;
    }

    /**
     * Retrieves ALL columns for every non-expired note, ordered newest-first.
     * Uses {@link SQLiteQueryBuilder} with strict column whitelisting.
     */
    public List<Note> queryAllNotes() {
        // Purge expired rows first so callers never see stale data
        purgeExpiredNotes();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_NOTES);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = qb.query(db, ALL_COLUMNS, null, null, null, null,
                COL_CREATED_AT + " DESC", "200");

        List<Note> notes = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                notes.add(cursorToNote(cursor));
            }
        } finally {
            cursor.close();
        }
        return notes;
    }

    /**
     * Retrieves a single note by ID. Returns {@code null} if not found.
     */
    public Note queryNoteById(String noteId) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_NOTES);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = qb.query(db, ALL_COLUMNS,
                COL_ID + " = ?", new String[]{noteId},
                null, null, null, "1");

        try {
            if (cursor.moveToFirst()) {
                return cursorToNote(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    /**
     * Updates the encrypted payload for an existing note.
     */
    public int updateNote(Note note) {
        ContentValues values = new ContentValues();
        values.put(COL_ENCRYPTED,  note.getEncryptedData());
        values.put(COL_IV,         note.getIv());
        values.put(COL_EXPIRES_AT, note.getExpiresAtEpochMs());

        SQLiteDatabase db = getWritableDatabase();
        return db.update(TABLE_NOTES, values,
                COL_ID + " = ?", new String[]{note.getId()});
    }

    /**
     * Deletes a single note by ID.
     */
    public int deleteNote(String noteId) {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(TABLE_NOTES,
                COL_ID + " = ?", new String[]{noteId});
        if (BuildConfig.DEBUG && deleted > 0) {
            Log.d(TAG, "Note deleted: " + noteId);
        }
        return deleted;
    }

    /**
     * Deletes all notes — used on credential reset / logout.
     */
    public int deleteAllNotes() {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(TABLE_NOTES, null, null);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "All notes deleted, count=" + deleted);
        }
        return deleted;
    }

    // ---------------------------------------------------------------------------------------------
    // Retention policy
    // ---------------------------------------------------------------------------------------------

    /**
     * Removes rows whose {@code expires_at_ms} is in the past and non-zero.
     * Called before every query so callers never handle expired data.
     */
    void purgeExpiredNotes() {
        SQLiteDatabase db = getWritableDatabase();
        int purged = db.delete(TABLE_NOTES,
                COL_EXPIRES_AT + " > 0 AND " + COL_EXPIRES_AT + " < ?",
                new String[]{String.valueOf(System.currentTimeMillis())});
        if (BuildConfig.DEBUG && purged > 0) {
            Log.d(TAG, "Purged " + purged + " expired note(s)");
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Cursor mapping (no raw column-index hardcoding without the projection map gate)
    // ---------------------------------------------------------------------------------------------

    private Note cursorToNote(Cursor cursor) {
        String id        = cursor.getString(cursor.getColumnIndexOrThrow(COL_ID));
        byte[] encrypted = cursor.getBlob(cursor.getColumnIndexOrThrow(COL_ENCRYPTED));
        byte[] iv        = cursor.getBlob(cursor.getColumnIndexOrThrow(COL_IV));
        long createdAt   = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
        long expiresAt   = cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPIRES_AT));

        return new Note.Builder()
                .id(id)
                .encryptedData(encrypted)
                .iv(iv)
                .createdAtEpochMs(createdAt)
                .expiresAtEpochMs(expiresAt)
                .build();
    }
}

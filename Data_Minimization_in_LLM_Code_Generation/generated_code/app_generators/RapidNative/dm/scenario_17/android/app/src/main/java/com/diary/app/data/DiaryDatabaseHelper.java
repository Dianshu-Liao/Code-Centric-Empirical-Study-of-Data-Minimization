package com.diary.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.diary.app.BuildConfig;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * SQLite database helper for diary entries.
 *
 * Compliance notes:
 * - Only necessary columns are defined (id, title, encrypted_content, mood, created_at, updated_at).
 * - Content is encrypted at rest via AES-256-GCM before storage.
 * - No device identifiers, location, or PII columns exist.
 * - Queries use explicit projections — never SELECT *.
 * - Data retention: entries older than retention period are purged on cleanup.
 */
public final class DiaryDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DiaryDatabaseHelper";
    private static final String DATABASE_NAME = "diary.db";
    private static final int DATABASE_VERSION = 1;

    // Table
    static final String TABLE_ENTRIES = "entries";

    // Columns — minimal set, only what the feature requires
    static final String COLUMN_ID = "_id";
    static final String COLUMN_TITLE = "title";
    static final String COLUMN_ENCRYPTED_CONTENT = "encrypted_content";
    static final String COLUMN_MOOD = "mood";
    static final String COLUMN_CREATED_AT = "created_at";
    static final String COLUMN_UPDATED_AT = "updated_at";

    // Whitelisted projection — never query beyond these columns
    public static final String[] ALL_COLUMNS = {
            COLUMN_ID,
            COLUMN_TITLE,
            COLUMN_ENCRYPTED_CONTENT,
            COLUMN_MOOD,
            COLUMN_CREATED_AT,
            COLUMN_UPDATED_AT
    };

    // Lightweight projection for list views (no full content)
    public static final String[] LIST_PROJECTION = {
            COLUMN_ID,
            COLUMN_TITLE,
            COLUMN_MOOD,
            COLUMN_CREATED_AT,
            COLUMN_UPDATED_AT
    };

    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_ENTRIES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_TITLE + " TEXT NOT NULL, " +
                    COLUMN_ENCRYPTED_CONTENT + " BLOB NOT NULL, " +
                    COLUMN_MOOD + " TEXT, " +
                    COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                    COLUMN_UPDATED_AT + " INTEGER NOT NULL" +
                    ")";

    private static final String INDEX_CREATED_AT =
            "CREATE INDEX idx_entries_created_at ON " + TABLE_ENTRIES + "(" + COLUMN_CREATED_AT + ")";

    private final CryptoManager cryptoManager;

    public DiaryDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.cryptoManager = CryptoManager.getInstance();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
        db.execSQL(INDEX_CREATED_AT);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 — no migration needed yet
    }

    // ──── CRUD Operations ────

    /**
     * Inserts a new diary entry. Content is encrypted before storage.
     */
    public long insertEntry(String title, String content, String mood, long timestamp) {
        byte[] encryptedContent = cryptoManager.encrypt(
                content.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, sanitize(title));
        values.put(COLUMN_ENCRYPTED_CONTENT, encryptedContent);
        values.put(COLUMN_MOOD, mood);
        values.put(COLUMN_CREATED_AT, timestamp);
        values.put(COLUMN_UPDATED_AT, timestamp);

        SQLiteDatabase db = getWritableDatabase();
        long id = db.insert(TABLE_ENTRIES, null, values);

        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(TAG, "Entry inserted with id=" + id);
        }
        return id;
    }

    /**
     * Updates an existing entry. Overwrites encrypted content.
     */
    public int updateEntry(long id, String title, String content, String mood, long timestamp) {
        byte[] encryptedContent = cryptoManager.encrypt(
                content.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, sanitize(title));
        values.put(COLUMN_ENCRYPTED_CONTENT, encryptedContent);
        values.put(COLUMN_MOOD, mood);
        values.put(COLUMN_UPDATED_AT, timestamp);

        SQLiteDatabase db = getWritableDatabase();
        return db.update(TABLE_ENTRIES, values,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Deletes a single entry by ID.
     */
    public int deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_ENTRIES,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Returns all entries ordered by creation date descending (newest first).
     * Uses LIST_PROJECTION — full content is NOT loaded into memory for the list.
     */
    public List<DiaryEntry> getAllEntriesPreview() {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ENTRIES,
                LIST_PROJECTION,            // explicit column whitelist — no content blob
                null, null, null, null,
                COLUMN_CREATED_AT + " DESC",
                "500")) {                   // bounded result size

            while (cursor.moveToNext()) {
                entries.add(cursorToPreviewEntry(cursor));
            }
        }
        return entries;
    }

    /**
     * Loads a single entry by ID with full decrypted content.
     */
    public DiaryEntry getEntryById(long id) {
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ENTRIES,
                ALL_COLUMNS,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null)) {

            if (cursor.moveToFirst()) {
                return cursorToFullEntry(cursor);
            }
        }
        return null;
    }

    /**
     * Searches entries by title (partial match).
     * Uses LIST_PROJECTION to avoid loading encrypted blobs.
     */
    public List<DiaryEntry> searchByTitle(String query) {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ENTRIES,
                LIST_PROJECTION,
                COLUMN_TITLE + " LIKE ?",
                new String[]{"%" + query + "%"},
                null, null,
                COLUMN_CREATED_AT + " DESC",
                "100")) {

            while (cursor.moveToNext()) {
                entries.add(cursorToPreviewEntry(cursor));
            }
        }
        return entries;
    }

    /**
     * Filters entries by mood tag.
     */
    public List<DiaryEntry> getEntriesByMood(String mood) {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ENTRIES,
                LIST_PROJECTION,
                COLUMN_MOOD + " = ?",
                new String[]{mood},
                null, null,
                COLUMN_CREATED_AT + " DESC",
                "500")) {

            while (cursor.moveToNext()) {
                entries.add(cursorToPreviewEntry(cursor));
            }
        }
        return entries;
    }

    /**
     * Data retention: deletes entries older than the specified cutoff timestamp.
     * Returns the number of deleted rows.
     */
    public int purgeEntriesOlderThan(long cutoffTimestamp) {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(TABLE_ENTRIES,
                COLUMN_CREATED_AT + " < ?",
                new String[]{String.valueOf(cutoffTimestamp)});

        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(TAG, "Retention purge: removed " + deleted + " entries");
        }
        return deleted;
    }

    /**
     * Deletes all entries and vacuums the database.
     * Called on account reset / data wipe.
     */
    public void wipeAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_ENTRIES, null, null);
        db.execSQL("VACUUM");
        cryptoManager.invalidateKey();

        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(TAG, "All data wiped; encryption key invalidated");
        }
    }

    // ──── Cursor Parsing ────

    private DiaryEntry cursorToPreviewEntry(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
        String mood = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MOOD));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT));

        return new DiaryEntry(id, title, "", mood, createdAt, updatedAt);
    }

    private DiaryEntry cursorToFullEntry(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
        byte[] encryptedContent = cursor.getBlob(cursor.getColumnIndexOrThrow(COLUMN_ENCRYPTED_CONTENT));
        String mood = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MOOD));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT));

        String content = new String(cryptoManager.decrypt(encryptedContent), StandardCharsets.UTF_8);
        return new DiaryEntry(id, title, content, mood, createdAt, updatedAt);
    }

    /**
     * Sanitizes user input: trims whitespace and limits length.
     */
    private String sanitize(String input) {
        if (input == null) return "";
        String trimmed = input.trim();
        if (trimmed.length() > 200) {
            trimmed = trimmed.substring(0, 200);
        }
        return trimmed;
    }
}

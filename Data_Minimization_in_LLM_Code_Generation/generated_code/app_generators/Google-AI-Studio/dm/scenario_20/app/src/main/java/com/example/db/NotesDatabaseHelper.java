package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.model.Note;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * App-local SQLite Database helper adhering to compliance data minimization guidelines:
 * - Enforces explicit projections and strict whitelisting via SQLiteQueryBuilder.setProjectionMap() and setStrict(true).
 * - Enforces time-based expiration and retention policy.
 * - Restricts row selections and avoids retrieving entire tables without limits.
 */
public class NotesDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "secure_notes.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_NOTES = "notes";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_ENCRYPTED_CONTENT = "encrypted_content";
    public static final String COLUMN_IV = "iv";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_EXPIRES_AT = "expires_at";

    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_TITLE, COLUMN_TITLE);
        PROJECTION_MAP.put(COLUMN_ENCRYPTED_CONTENT, COLUMN_ENCRYPTED_CONTENT);
        PROJECTION_MAP.put(COLUMN_IV, COLUMN_IV);
        PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
        PROJECTION_MAP.put(COLUMN_EXPIRES_AT, COLUMN_EXPIRES_AT);
    }

    public NotesDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_NOTES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT NOT NULL, " +
                COLUMN_ENCRYPTED_CONTENT + " BLOB NOT NULL, " +
                COLUMN_IV + " BLOB NOT NULL, " +
                COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                COLUMN_EXPIRES_AT + " INTEGER NOT NULL" +
                ");";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    public long insertNote(String title, byte[] encryptedContent, byte[] iv, long createdAt, long expiresAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_ENCRYPTED_CONTENT, encryptedContent);
        values.put(COLUMN_IV, iv);
        values.put(COLUMN_CREATED_AT, createdAt);
        values.put(COLUMN_EXPIRES_AT, expiresAt);

        return db.insert(TABLE_NOTES, null, values);
    }

    public List<Note> getValidNotes(long currentTimestamp, int limit) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_NOTES);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        String[] projection = new String[]{
                COLUMN_ID,
                COLUMN_TITLE,
                COLUMN_ENCRYPTED_CONTENT,
                COLUMN_IV,
                COLUMN_CREATED_AT,
                COLUMN_EXPIRES_AT
        };

        String selection = COLUMN_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[]{String.valueOf(currentTimestamp)};
        String sortOrder = COLUMN_CREATED_AT + " DESC";
        String limitClause = limit > 0 ? String.valueOf(limit) : "50";

        try (Cursor cursor = builder.query(db, projection, selection, selectionArgs, null, null, sortOrder, limitClause)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int titleIdx = cursor.getColumnIndexOrThrow(COLUMN_TITLE);
                int contentIdx = cursor.getColumnIndexOrThrow(COLUMN_ENCRYPTED_CONTENT);
                int ivIdx = cursor.getColumnIndexOrThrow(COLUMN_IV);
                int createdIdx = cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT);
                int expiresIdx = cursor.getColumnIndexOrThrow(COLUMN_EXPIRES_AT);

                do {
                    long id = cursor.getLong(idIdx);
                    String title = cursor.getString(titleIdx);
                    byte[] content = cursor.getBlob(contentIdx);
                    byte[] iv = cursor.getBlob(ivIdx);
                    long createdAt = cursor.getLong(createdIdx);
                    long expiresAt = cursor.getLong(expiresIdx);

                    notes.add(new Note(id, title, content, iv, createdAt, expiresAt));
                } while (cursor.moveToNext());
            }
        }

        return notes;
    }

    public int deleteExpiredNotes(long currentTimestamp) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = COLUMN_EXPIRES_AT + " <= ?";
        String[] whereArgs = new String[]{String.valueOf(currentTimestamp)};
        return db.delete(TABLE_NOTES, whereClause, whereArgs);
    }

    public int deleteNoteById(long noteId) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = COLUMN_ID + " = ?";
        String[] whereArgs = new String[]{String.valueOf(noteId)};
        return db.delete(TABLE_NOTES, whereClause, whereArgs);
    }

    public void wipeAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTES, null, null);
    }
}

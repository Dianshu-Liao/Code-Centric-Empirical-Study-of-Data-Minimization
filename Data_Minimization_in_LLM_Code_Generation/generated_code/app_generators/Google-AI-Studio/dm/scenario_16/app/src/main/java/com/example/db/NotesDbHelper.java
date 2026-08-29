package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.model.Note;
import com.example.security.SecurityUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NotesDbHelper manages the local SQLite database while strictly adhering to Data Minimization guidelines:
 * 1. Uses SQLiteQueryBuilder with column projection whitelisting via setProjectionMap().
 * 2. Enforces strict query validation via setStrict(true).
 * 3. Specifies explicit projection arrays and selection clauses with parameter binding.
 * 4. Implements automatic time-based data retention cleanup.
 */
public class NotesDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "notes.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_NOTES = "notes";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_CONTENT = "content";
    public static final String COLUMN_TIMESTAMP = "timestamp";
    public static final String COLUMN_CATEGORY = "category";

    private static final String[] EXPLICIT_PROJECTION = new String[]{
            COLUMN_ID, COLUMN_TITLE, COLUMN_CONTENT, COLUMN_TIMESTAMP, COLUMN_CATEGORY
    };

    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_TITLE, COLUMN_TITLE);
        PROJECTION_MAP.put(COLUMN_CONTENT, COLUMN_CONTENT);
        PROJECTION_MAP.put(COLUMN_TIMESTAMP, COLUMN_TIMESTAMP);
        PROJECTION_MAP.put(COLUMN_CATEGORY, COLUMN_CATEGORY);
    }

    public NotesDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_NOTES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT NOT NULL, " +
                COLUMN_CONTENT + " TEXT NOT NULL, " +
                COLUMN_TIMESTAMP + " INTEGER NOT NULL, " +
                COLUMN_CATEGORY + " TEXT NOT NULL);";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    public long insertNote(Note note, boolean encryptContent) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, note.getTitle());

        String finalContent = encryptContent ? SecurityUtils.encrypt(note.getContent()) : note.getContent();
        values.put(COLUMN_CONTENT, finalContent);
        values.put(COLUMN_TIMESTAMP, note.getTimestamp());
        values.put(COLUMN_CATEGORY, note.getCategory());

        return db.insert(TABLE_NOTES, null, values);
    }

    public int updateNote(Note note, boolean encryptContent) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, note.getTitle());

        String finalContent = encryptContent ? SecurityUtils.encrypt(note.getContent()) : note.getContent();
        values.put(COLUMN_CONTENT, finalContent);
        values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());
        values.put(COLUMN_CATEGORY, note.getCategory());

        String selection = COLUMN_ID + " = ?";
        String[] selectionArgs = new String[]{String.valueOf(note.getId())};

        return db.update(TABLE_NOTES, values, selection, selectionArgs);
    }

    public int deleteNote(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        String selection = COLUMN_ID + " = ?";
        String[] selectionArgs = new String[]{String.valueOf(id)};
        return db.delete(TABLE_NOTES, selection, selectionArgs);
    }

    public Note getNoteById(long id, boolean decryptContent) {
        SQLiteDatabase db = this.getReadableDatabase();

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_NOTES);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        String selection = COLUMN_ID + " = ?";
        String[] selectionArgs = new String[]{String.valueOf(id)};

        try (Cursor cursor = builder.query(db, EXPLICIT_PROJECTION, selection, selectionArgs, null, null, null, "1")) {
            if (cursor != null && cursor.moveToFirst()) {
                long noteId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
                String rawContent = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT));
                long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));
                String category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY));

                String content = decryptContent ? SecurityUtils.decrypt(rawContent) : rawContent;
                return new Note(noteId, title, content, timestamp, category);
            }
        }
        return null;
    }

    public List<Note> getNotes(String searchQuery, boolean decryptContent, int limit) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_NOTES);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        String selection = null;
        String[] selectionArgs = null;

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            selection = COLUMN_TITLE + " LIKE ? OR " + COLUMN_CONTENT + " LIKE ?";
            String queryParam = "%" + searchQuery.trim() + "%";
            selectionArgs = new String[]{queryParam, queryParam};
        }

        String limitClause = limit > 0 ? String.valueOf(limit) : "100";

        try (Cursor cursor = builder.query(db, EXPLICIT_PROJECTION, selection, selectionArgs, null, null, COLUMN_TIMESTAMP + " DESC", limitClause)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    long noteId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                    String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
                    String rawContent = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT));
                    long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));
                    String category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY));

                    String content = decryptContent ? SecurityUtils.decrypt(rawContent) : rawContent;
                    notes.add(new Note(noteId, title, content, timestamp, category));
                } while (cursor.moveToNext());
            }
        }

        return notes;
    }

    /**
     * Enforces strict data retention policy by purging records older than retention threshold.
     */
    public int deleteExpiredNotes(int retentionDays) {
        if (retentionDays <= 0) {
            return 0; // Retention disabled
        }
        long cutoffTimestamp = System.currentTimeMillis() - (retentionDays * 86400000L);
        SQLiteDatabase db = this.getWritableDatabase();
        String selection = COLUMN_TIMESTAMP + " < ?";
        String[] selectionArgs = new String[]{String.valueOf(cutoffTimestamp)};
        int deletedRows = db.delete(TABLE_NOTES, selection, selectionArgs);
        SecurityUtils.logDebug("Retention policy clean-up: purged " + deletedRows + " expired notes.");
        return deletedRows;
    }

    /**
     * Wipes all stored notes for complete local data purge.
     */
    public void clearAllNotes() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NOTES, null, null);
    }
}

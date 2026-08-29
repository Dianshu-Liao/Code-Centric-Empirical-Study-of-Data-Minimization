package com.example.diary.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.diary.Logger;
import com.example.diary.model.DiaryEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite Database Helper adhering to compliance and data minimization guidelines:
 * - Uses strict column whitelisting and projection maps.
 * - Restricts row selections and bounds result sizes.
 * - Implements time-based retention cleanup.
 */
public class DiaryDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "DiaryDbHelper";
    private static final String DATABASE_NAME = "diary_local.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_ENTRIES = "entries";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TIMESTAMP = "timestamp";
    public static final String COLUMN_CONTENT = "content";
    public static final String COLUMN_MOOD_TAG = "mood_tag";

    // Column Projection Map for SQLiteQueryBuilder column whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_TIMESTAMP, COLUMN_TIMESTAMP);
        PROJECTION_MAP.put(COLUMN_CONTENT, COLUMN_CONTENT);
        PROJECTION_MAP.put(COLUMN_MOOD_TAG, COLUMN_MOOD_TAG);
    }

    public DiaryDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_ENTRIES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TIMESTAMP + " INTEGER NOT NULL, "
                + COLUMN_CONTENT + " TEXT NOT NULL, "
                + COLUMN_MOOD_TAG + " TEXT"
                + ");";
        db.execSQL(createTableQuery);
        Logger.d(TAG, "Database table created successfully");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        onCreate(db);
    }

    /**
     * Inserts a new diary entry.
     */
    public long insertEntry(DiaryEntry entry) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TIMESTAMP, entry.getDateTimestamp());
        values.put(COLUMN_CONTENT, entry.getContent());
        values.put(COLUMN_MOOD_TAG, entry.getMoodTag() != null ? entry.getMoodTag() : "");

        long id = db.insert(TABLE_ENTRIES, null, values);
        Logger.d(TAG, "Inserted diary entry");
        return id;
    }

    /**
     * Retrieves recent entries with strict column whitelisting and bounded result size (Data Minimization).
     */
    public List<DiaryEntry> getRecentEntries(int limit, int offset) {
        List<DiaryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_ENTRIES);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true);

        String[] projection = new String[]{COLUMN_ID, COLUMN_TIMESTAMP, COLUMN_CONTENT, COLUMN_MOOD_TAG};
        String limitClause = offset + ", " + limit;

        try (Cursor cursor = builder.query(
                db,
                projection,
                null,
                null,
                null,
                null,
                COLUMN_TIMESTAMP + " DESC",
                limitClause
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int timeIdx = cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP);
                int contentIdx = cursor.getColumnIndexOrThrow(COLUMN_CONTENT);
                int moodIdx = cursor.getColumnIndexOrThrow(COLUMN_MOOD_TAG);

                do {
                    long id = cursor.getLong(idIdx);
                    long timestamp = cursor.getLong(timeIdx);
                    String content = cursor.getString(contentIdx);
                    String mood = cursor.getString(moodIdx);

                    DiaryEntry entry = new DiaryEntry(timestamp, content, mood);
                    entry.setId(id);
                    entries.add(entry);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Logger.e(TAG, "Error querying database", e);
        }

        return entries;
    }

    /**
     * Deletes a specific diary entry by ID.
     */
    public int deleteEntry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_ENTRIES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Time-based expiry cleanup policy: Deletes entries older than specified cutoff timestamp.
     */
    public int purgeEntriesOlderThan(long cutoffTimestamp) {
        SQLiteDatabase db = getWritableDatabase();
        int deletedRows = db.delete(TABLE_ENTRIES, COLUMN_TIMESTAMP + " < ?", new String[]{String.valueOf(cutoffTimestamp)});
        Logger.d(TAG, "Purged expired entries count: " + deletedRows);
        return deletedRows;
    }
}

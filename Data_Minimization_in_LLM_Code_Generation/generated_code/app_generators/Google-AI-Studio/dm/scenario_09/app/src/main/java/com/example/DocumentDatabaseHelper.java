package com.example;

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
 * App-local SQLite Database Helper following Data Minimization Guidelines:
 * - Enforces explicit column projections and whitelisting via SQLiteQueryBuilder.setProjectionMap().
 * - Enables SQLiteQueryBuilder.setStrict(true) to prevent SQL injection and unauthorized column access.
 * - Applies row-level predicates and bounds query results with LIMIT.
 * - Implements time-based retention policy to purge expired cached metadata records.
 */
public class DocumentDatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DocumentDatabaseHelper";
    private static final String DATABASE_NAME = "document_metadata.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_DOCUMENTS = "documents";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_URI = "uri";
    public static final String COLUMN_NAME = "display_name";
    public static final String COLUMN_SIZE = "size_bytes";
    public static final String COLUMN_MIME = "mime_type";
    public static final String COLUMN_MODIFIED = "last_modified";
    public static final String COLUMN_FLAGS = "flags";
    public static final String COLUMN_ADDED_TIMESTAMP = "added_timestamp";

    // Column Projection Map for SQLiteQueryBuilder whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_URI, COLUMN_URI);
        PROJECTION_MAP.put(COLUMN_NAME, COLUMN_NAME);
        PROJECTION_MAP.put(COLUMN_SIZE, COLUMN_SIZE);
        PROJECTION_MAP.put(COLUMN_MIME, COLUMN_MIME);
        PROJECTION_MAP.put(COLUMN_MODIFIED, COLUMN_MODIFIED);
        PROJECTION_MAP.put(COLUMN_FLAGS, COLUMN_FLAGS);
        PROJECTION_MAP.put(COLUMN_ADDED_TIMESTAMP, COLUMN_ADDED_TIMESTAMP);
    }

    public DocumentDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TABLE = "CREATE TABLE " + TABLE_DOCUMENTS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_URI + " TEXT UNIQUE NOT NULL, " +
                COLUMN_NAME + " TEXT NOT NULL, " +
                COLUMN_SIZE + " INTEGER, " +
                COLUMN_MIME + " TEXT, " +
                COLUMN_MODIFIED + " INTEGER, " +
                COLUMN_FLAGS + " INTEGER, " +
                COLUMN_ADDED_TIMESTAMP + " INTEGER NOT NULL);";
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DOCUMENTS);
        onCreate(db);
    }

    /**
     * Inserts or updates document metadata.
     */
    public long insertOrUpdateDocument(DocumentMetadata doc) {
        if (doc == null || doc.getUriString() == null) {
            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_URI, doc.getUriString());
        values.put(COLUMN_NAME, doc.getDisplayName());
        values.put(COLUMN_SIZE, doc.getSizeBytes());
        values.put(COLUMN_MIME, doc.getMimeType());
        values.put(COLUMN_MODIFIED, doc.getLastModified());
        values.put(COLUMN_FLAGS, doc.getFlags());
        values.put(COLUMN_ADDED_TIMESTAMP, System.currentTimeMillis());

        long result = db.insertWithOnConflict(TABLE_DOCUMENTS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Document inserted or updated with row ID: " + result);
        }
        return result;
    }

    /**
     * Retrieves document list using strict query builder with whitelisted projection map,
     * optional row predicates, and row bounds.
     */
    public List<DocumentMetadata> getDocuments(String searchQuery, int limit) {
        List<DocumentMetadata> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_DOCUMENTS);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true); // Enforce column whitelisting & query safety

        String selection = null;
        String[] selectionArgs = null;

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            selection = COLUMN_NAME + " LIKE ?";
            selectionArgs = new String[]{"%" + searchQuery.trim() + "%"};
        }

        String[] projection = new String[]{
                COLUMN_ID, COLUMN_URI, COLUMN_NAME, COLUMN_SIZE, COLUMN_MIME, COLUMN_MODIFIED, COLUMN_FLAGS
        };

        String limitString = limit > 0 ? String.valueOf(limit) : "100";

        try (Cursor cursor = builder.query(db, projection, selection, selectionArgs, null, null, COLUMN_ADDED_TIMESTAMP + " DESC", limitString)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int uriIdx = cursor.getColumnIndexOrThrow(COLUMN_URI);
                int nameIdx = cursor.getColumnIndexOrThrow(COLUMN_NAME);
                int sizeIdx = cursor.getColumnIndexOrThrow(COLUMN_SIZE);
                int mimeIdx = cursor.getColumnIndexOrThrow(COLUMN_MIME);
                int modIdx = cursor.getColumnIndexOrThrow(COLUMN_MODIFIED);
                int flagsIdx = cursor.getColumnIndexOrThrow(COLUMN_FLAGS);

                do {
                    DocumentMetadata doc = new DocumentMetadata();
                    doc.setId(cursor.getLong(idIdx));
                    doc.setUriString(cursor.getString(uriIdx));
                    doc.setDisplayName(cursor.getString(nameIdx));
                    doc.setSizeBytes(cursor.getLong(sizeIdx));
                    doc.setMimeType(cursor.getString(mimeIdx));
                    doc.setLastModified(cursor.getLong(modIdx));
                    doc.setFlags(cursor.getInt(flagsIdx));
                    list.add(doc);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error executing strict document query", e);
            }
        }

        return list;
    }

    /**
     * Deletes a single document record by URI.
     */
    public int deleteDocumentByUri(String uriString) {
        if (uriString == null) return 0;
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_DOCUMENTS, COLUMN_URI + " = ?", new String[]{uriString});
    }

    /**
     * Clears all document metadata records from local storage.
     */
    public int clearAllDocuments() {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_DOCUMENTS, null, null);
    }

    /**
     * Time-based retention policy cleanup: Purges cached metadata records older than maxAgeMillis.
     */
    public int purgeExpiredDocuments(long maxAgeMillis) {
        long cutoffTimestamp = System.currentTimeMillis() - maxAgeMillis;
        SQLiteDatabase db = getWritableDatabase();
        int rowsDeleted = db.delete(TABLE_DOCUMENTS, COLUMN_ADDED_TIMESTAMP + " < ?", new String[]{String.valueOf(cutoffTimestamp)});
        if (BuildConfig.DEBUG && rowsDeleted > 0) {
            Log.d(TAG, "Purged " + rowsDeleted + " expired metadata record(s) from local database.");
        }
        return rowsDeleted;
    }
}

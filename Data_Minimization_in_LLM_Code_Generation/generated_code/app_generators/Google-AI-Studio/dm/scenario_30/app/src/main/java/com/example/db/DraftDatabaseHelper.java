package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import com.example.BuildConfig;
import com.example.model.DraftMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite Database Helper for local draft messages.
 * 
 * Compliance Data Minimization Practices Implemented:
 * 1. Column Whitelisting: Strict projection map configured on SQLiteQueryBuilder.
 * 2. Strict Querying: Enabled setStrict(true) on SQLiteQueryBuilder.
 * 3. Row-Level Predicates: Filtering queries to active, non-expired records.
 * 4. Bounded Queries: Results restricted via LIMIT clauses to prevent memory overuse.
 * 5. Time-Based Expiry: Automatic purge of expired drafts upon database access.
 * 6. Guarded Logging: Operational logs restricted to BuildConfig.DEBUG without logging sensitive content.
 */
public class DraftDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DraftDbHelper";
    private static final String DATABASE_NAME = "draft_messages.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_DRAFTS = "drafts";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_RECIPIENT = "recipient";
    public static final String COLUMN_SUBJECT = "subject";
    public static final String COLUMN_BODY = "body";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_EXPIRATION_TIME = "expiration_time";

    // Column whitelist projection map for setProjectionMap()
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_RECIPIENT, COLUMN_RECIPIENT);
        PROJECTION_MAP.put(COLUMN_SUBJECT, COLUMN_SUBJECT);
        PROJECTION_MAP.put(COLUMN_BODY, COLUMN_BODY);
        PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
        PROJECTION_MAP.put(COLUMN_EXPIRATION_TIME, COLUMN_EXPIRATION_TIME);
    }

    public DraftDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_DRAFTS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_RECIPIENT + " TEXT, "
                + COLUMN_SUBJECT + " TEXT, "
                + COLUMN_BODY + " TEXT, "
                + COLUMN_CREATED_AT + " INTEGER, "
                + COLUMN_EXPIRATION_TIME + " INTEGER)";
        db.execSQL(createTableQuery);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Drafts table created successfully.");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }

    /**
     * Inserts a new draft message.
     *
     * @param recipient Recipient address/name
     * @param subject Subject line
     * @param body Message content
     * @param retentionDurationMs Retention window in milliseconds
     * @return inserted row ID or -1 on error
     */
    public long insertDraft(String recipient, String subject, String body, long retentionDurationMs) {
        SQLiteDatabase db = getWritableDatabase();
        
        // Auto-purge stale drafts before inserting new record
        purgeExpiredDrafts(db);

        long now = System.currentTimeMillis();
        long expTime = now + retentionDurationMs;

        ContentValues values = new ContentValues();
        values.put(COLUMN_RECIPIENT, recipient != null ? recipient : "");
        values.put(COLUMN_SUBJECT, subject != null ? subject : "");
        values.put(COLUMN_BODY, body != null ? body : "");
        values.put(COLUMN_CREATED_AT, now);
        values.put(COLUMN_EXPIRATION_TIME, expTime);

        long resultId = db.insert(TABLE_DRAFTS, null, values);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Draft inserted with ID: " + resultId + " (content redacted for data minimization)");
        }

        return resultId;
    }

    /**
     * Queries valid, unexpired drafts using SQLiteQueryBuilder with strict projections and row-level predicates.
     *
     * @param limit Maximum number of records to retrieve (bounded query)
     * @return List of active DraftMessage objects
     */
    public List<DraftMessage> getActiveDrafts(int limit) {
        List<DraftMessage> drafts = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        // Enforce automatic data retention cleanup
        purgeExpiredDrafts(db);

        // 1. Configure SQLiteQueryBuilder for strict projection mapping
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_DRAFTS);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true); // Enforce strict projection mapping compliance

        // 2. Define explicit column projection (whitelisting required columns)
        String[] projection = new String[] {
                COLUMN_ID,
                COLUMN_RECIPIENT,
                COLUMN_SUBJECT,
                COLUMN_BODY,
                COLUMN_CREATED_AT,
                COLUMN_EXPIRATION_TIME
        };

        // 3. Apply row-level predicate to filter out expired records
        String selection = COLUMN_EXPIRATION_TIME + " > ?";
        String[] selectionArgs = new String[] { String.valueOf(System.currentTimeMillis()) };

        // 4. Bound result size using limit clause
        String limitClause = limit > 0 ? String.valueOf(limit) : "50";

        Cursor cursor = null;
        try {
            cursor = builder.query(
                    db,
                    projection,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    COLUMN_CREATED_AT + " DESC",
                    limitClause
            );

            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int recipientIdx = cursor.getColumnIndexOrThrow(COLUMN_RECIPIENT);
                int subjectIdx = cursor.getColumnIndexOrThrow(COLUMN_SUBJECT);
                int bodyIdx = cursor.getColumnIndexOrThrow(COLUMN_BODY);
                int createdIdx = cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT);
                int expIdx = cursor.getColumnIndexOrThrow(COLUMN_EXPIRATION_TIME);

                do {
                    DraftMessage draft = new DraftMessage(
                            cursor.getLong(idIdx),
                            cursor.getString(recipientIdx),
                            cursor.getString(subjectIdx),
                            cursor.getString(bodyIdx),
                            cursor.getLong(createdIdx),
                            cursor.getLong(expIdx)
                    );
                    drafts.add(draft);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error executing strict projection query", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Retrieved " + drafts.size() + " active drafts from database.");
        }

        return drafts;
    }

    /**
     * Deletes a specific draft by ID.
     */
    public boolean deleteDraft(long id) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = COLUMN_ID + " = ?";
        String[] whereArgs = new String[] { String.valueOf(id) };

        int rows = db.delete(TABLE_DRAFTS, whereClause, whereArgs);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Deleted draft ID " + id + ", rows affected: " + rows);
        }

        return rows > 0;
    }

    /**
     * Purges all expired draft messages from the database to comply with time-based data retention policies.
     */
    public int purgeExpiredDrafts() {
        return purgeExpiredDrafts(getWritableDatabase());
    }

    private int purgeExpiredDrafts(SQLiteDatabase db) {
        String whereClause = COLUMN_EXPIRATION_TIME + " <= ?";
        String[] whereArgs = new String[] { String.valueOf(System.currentTimeMillis()) };

        int deletedCount = db.delete(TABLE_DRAFTS, whereClause, whereArgs);

        if (deletedCount > 0 && BuildConfig.DEBUG) {
            Log.d(TAG, "Data Minimization Purge: Removed " + deletedCount + " expired draft records.");
        }

        return deletedCount;
    }

    /**
     * Clear all drafts (used during logout or user reset events).
     */
    public void deleteAllDrafts() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_DRAFTS, null, null);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Data Minimization Action: All local draft records purged.");
        }
    }
}

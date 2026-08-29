package com.example.scenario30;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.Map;

public final class DraftRepository extends SQLiteOpenHelper {
    private static final String DB_NAME = "drafts.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE_DRAFTS = "drafts";

    private static final String COL_ID = "_id";
    private static final String COL_MESSAGE = "message";
    private static final String COL_UPDATED_AT = "updated_at";
    private static final String COL_EXPIRES_AT = "expires_at";

    private static final long DRAFT_TTL_MS = 7L * 24L * 60L * 60L * 1000L;

    private static final String[] PROJECTION_LATEST_DRAFT = new String[] {
            COL_ID,
            COL_MESSAGE,
            COL_UPDATED_AT,
            COL_EXPIRES_AT
    };

    private final Map<String, String> projectionMap = new HashMap<>();

    public DraftRepository(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        projectionMap.put(COL_ID, COL_ID);
        projectionMap.put(COL_MESSAGE, COL_MESSAGE);
        projectionMap.put(COL_UPDATED_AT, COL_UPDATED_AT);
        projectionMap.put(COL_EXPIRES_AT, COL_EXPIRES_AT);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_DRAFTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MESSAGE + " TEXT NOT NULL, "
                + COL_UPDATED_AT + " INTEGER NOT NULL, "
                + COL_EXPIRES_AT + " INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX idx_drafts_updated_at ON " + TABLE_DRAFTS + "(" + COL_UPDATED_AT + ")");
        db.execSQL("CREATE INDEX idx_drafts_expires_at ON " + TABLE_DRAFTS + "(" + COL_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }

    public void saveDraft(String message) {
        long now = System.currentTimeMillis();
        long expiresAt = now + DRAFT_TTL_MS;
        SQLiteDatabase db = getWritableDatabase();

        pruneExpired(db, now);

        ContentValues values = new ContentValues();
        values.put(COL_MESSAGE, message);
        values.put(COL_UPDATED_AT, now);
        values.put(COL_EXPIRES_AT, expiresAt);
        db.insert(TABLE_DRAFTS, null, values);

        // Keep only the most recent draft row to minimize local retention.
        db.delete(
                TABLE_DRAFTS,
                COL_ID + " NOT IN (SELECT " + COL_ID + " FROM " + TABLE_DRAFTS + " ORDER BY " + COL_UPDATED_AT + " DESC LIMIT 1)",
                null
        );
    }

    public DraftMessage getLatestValidDraft() {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = getReadableDatabase();
        pruneExpired(db, now);

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_DRAFTS);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true);

        String selection = COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[] {String.valueOf(now)};

        Cursor cursor = qb.query(
                db,
                PROJECTION_LATEST_DRAFT,
                selection,
                selectionArgs,
                null,
                null,
                COL_UPDATED_AT + " DESC",
                "1"
        );

        try {
            if (cursor.moveToFirst()) {
                return new DraftMessage(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_MESSAGE)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_UPDATED_AT)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPIRES_AT))
                );
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    public void clearAllDrafts() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_DRAFTS, null, null);
    }

    private void pruneExpired(SQLiteDatabase db, long now) {
        db.delete(TABLE_DRAFTS, COL_EXPIRES_AT + " <= ?", new String[] {String.valueOf(now)});
    }
}

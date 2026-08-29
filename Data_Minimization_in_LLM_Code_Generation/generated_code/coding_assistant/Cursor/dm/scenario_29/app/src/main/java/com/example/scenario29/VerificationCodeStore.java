package com.example.scenario29;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.Map;

public final class VerificationCodeStore {
    private static final String DB_NAME = "verification_codes.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_CODES = "verification_codes";
    private static final String COL_ID = "_id";
    private static final String COL_FLOW_ID = "flow_id";
    private static final String COL_CODE_ENCRYPTED = "code_encrypted";
    private static final String COL_CREATED_AT = "created_at";
    private static final String COL_EXPIRES_AT = "expires_at";

    private static final String[] CONSUME_PROJECTION = new String[]{
            COL_ID, COL_FLOW_ID, COL_CODE_ENCRYPTED, COL_CREATED_AT, COL_EXPIRES_AT
    };
    private static final Map<String, String> PROJECTION_MAP = createProjectionMap();
    private static final long MIN_TTL_MILLIS = 15_000L;
    private static final long MAX_TTL_MILLIS = 15 * 60_000L;

    private final DatabaseHelper dbHelper;
    private final CryptoManager cryptoManager;

    public VerificationCodeStore(Context context) {
        this.dbHelper = new DatabaseHelper(context.getApplicationContext());
        this.cryptoManager = new CryptoManager();
    }

    public synchronized long saveCode(String flowId, String plainCode, long ttlMillis)
            throws GeneralSecurityException {
        long now = System.currentTimeMillis();
        long boundedTtl = Math.max(MIN_TTL_MILLIS, Math.min(ttlMillis, MAX_TTL_MILLIS));
        long expiresAt = now + boundedTtl;

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        deleteByFlowId(db, flowId);

        ContentValues values = new ContentValues();
        values.put(COL_FLOW_ID, flowId);
        values.put(COL_CODE_ENCRYPTED, cryptoManager.encrypt(plainCode));
        values.put(COL_CREATED_AT, now);
        values.put(COL_EXPIRES_AT, expiresAt);
        return db.insertOrThrow(TABLE_CODES, null, values);
    }

    public synchronized VerificationCode consumeCode(String flowId) throws GeneralSecurityException {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        purgeExpiredInternal(db, now);

        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(TABLE_CODES);
        queryBuilder.setProjectionMap(PROJECTION_MAP);
        queryBuilder.setStrict(true);

        String selection = COL_FLOW_ID + " = ? AND " + COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[]{flowId, String.valueOf(now)};

        try (Cursor cursor = queryBuilder.query(
                db,
                CONSUME_PROJECTION,
                selection,
                selectionArgs,
                null,
                null,
                COL_CREATED_AT + " DESC",
                "1")) {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }

            long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
            String storedFlowId = cursor.getString(cursor.getColumnIndexOrThrow(COL_FLOW_ID));
            String encrypted = cursor.getString(cursor.getColumnIndexOrThrow(COL_CODE_ENCRYPTED));
            long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
            long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPIRES_AT));
            String plainCode = cryptoManager.decrypt(encrypted);

            String deleteSelection = COL_ID + " = ? AND " + COL_FLOW_ID + " = ?";
            String[] deleteArgs = new String[]{String.valueOf(id), flowId};
            db.delete(TABLE_CODES, deleteSelection, deleteArgs);

            return new VerificationCode(id, storedFlowId, plainCode, createdAt, expiresAt);
        }
    }

    public synchronized int purgeExpired() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return purgeExpiredInternal(db, System.currentTimeMillis());
    }

    private int purgeExpiredInternal(SQLiteDatabase db, long nowMillis) {
        String selection = COL_EXPIRES_AT + " <= ?";
        String[] args = new String[]{String.valueOf(nowMillis)};
        return db.delete(TABLE_CODES, selection, args);
    }

    private void deleteByFlowId(SQLiteDatabase db, String flowId) {
        String selection = COL_FLOW_ID + " = ?";
        String[] args = new String[]{flowId};
        db.delete(TABLE_CODES, selection, args);
    }

    private static Map<String, String> createProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(COL_ID, COL_ID);
        map.put(COL_FLOW_ID, COL_FLOW_ID);
        map.put(COL_CODE_ENCRYPTED, COL_CODE_ENCRYPTED);
        map.put(COL_CREATED_AT, COL_CREATED_AT);
        map.put(COL_EXPIRES_AT, COL_EXPIRES_AT);
        return map;
    }

    private static final class DatabaseHelper extends SQLiteOpenHelper {
        DatabaseHelper(Context context) {
            super(context, DB_NAME, null, DB_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE " + TABLE_CODES + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_FLOW_ID + " TEXT NOT NULL, " +
                    COL_CODE_ENCRYPTED + " TEXT NOT NULL, " +
                    COL_CREATED_AT + " INTEGER NOT NULL, " +
                    COL_EXPIRES_AT + " INTEGER NOT NULL" +
                    ")");
            db.execSQL("CREATE INDEX idx_verification_codes_flow_id ON " + TABLE_CODES + "(" + COL_FLOW_ID + ")");
            db.execSQL("CREATE INDEX idx_verification_codes_expires_at ON " + TABLE_CODES + "(" + COL_EXPIRES_AT + ")");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_CODES);
            onCreate(db);
        }
    }
}

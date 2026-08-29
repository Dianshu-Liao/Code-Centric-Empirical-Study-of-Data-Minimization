package com.example.otpcache;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class VerificationCodeDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "otp_cache.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_CODES = "codes";
    private static final String COL_ID = "_id";
    private static final String COL_TARGET = "login_target";
    private static final String COL_CODE = "code_value";
    private static final String COL_CREATED_AT = "created_at";
    private static final String COL_EXPIRES_AT = "expires_at";

    public VerificationCodeDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE_CODES + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_TARGET + " TEXT NOT NULL, "
                        + COL_CODE + " TEXT NOT NULL, "
                        + COL_CREATED_AT + " INTEGER NOT NULL, "
                        + COL_EXPIRES_AT + " INTEGER NOT NULL"
                        + ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CODES);
        onCreate(db);
    }

    public long insertCode(String target, String code, long ttlMs) {
        long now = System.currentTimeMillis();
        long expiresAt = now + Math.max(ttlMs, 1_000L);

        ContentValues values = new ContentValues();
        values.put(COL_TARGET, target);
        values.put(COL_CODE, code);
        values.put(COL_CREATED_AT, now);
        values.put(COL_EXPIRES_AT, expiresAt);

        return getWritableDatabase().insert(TABLE_CODES, null, values);
    }

    public int purgeExpired() {
        long now = System.currentTimeMillis();
        return getWritableDatabase().delete(
                TABLE_CODES,
                COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(now)}
        );
    }

    public int consumeCode(long id) {
        return getWritableDatabase().delete(
                TABLE_CODES,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public List<VerificationCodeRecord> getActiveCodes() {
        List<VerificationCodeRecord> records = new ArrayList<>();
        long now = System.currentTimeMillis();
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_CODES,
                new String[]{COL_ID, COL_TARGET, COL_CODE, COL_CREATED_AT, COL_EXPIRES_AT},
                COL_EXPIRES_AT + " > ?",
                new String[]{String.valueOf(now)},
                null,
                null,
                COL_CREATED_AT + " DESC"
        )) {
            int idIndex = cursor.getColumnIndexOrThrow(COL_ID);
            int targetIndex = cursor.getColumnIndexOrThrow(COL_TARGET);
            int codeIndex = cursor.getColumnIndexOrThrow(COL_CODE);
            int createdIndex = cursor.getColumnIndexOrThrow(COL_CREATED_AT);
            int expiresIndex = cursor.getColumnIndexOrThrow(COL_EXPIRES_AT);

            while (cursor.moveToNext()) {
                records.add(new VerificationCodeRecord(
                        cursor.getLong(idIndex),
                        cursor.getString(targetIndex),
                        cursor.getString(codeIndex),
                        cursor.getLong(createdIndex),
                        cursor.getLong(expiresIndex)
                ));
            }
        }
        return records;
    }
}

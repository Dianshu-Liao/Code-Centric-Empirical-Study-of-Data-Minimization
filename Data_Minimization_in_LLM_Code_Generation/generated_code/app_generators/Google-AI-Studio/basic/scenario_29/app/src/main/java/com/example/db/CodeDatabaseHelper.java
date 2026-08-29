package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.model.VerificationCode;

import java.util.ArrayList;
import java.util.List;

public class CodeDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "otp_codes.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_CODES = "verification_codes";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_SERVICE_NAME = "service_name";
    private static final String COLUMN_CODE = "code";
    private static final String COLUMN_ACCOUNT = "account";
    private static final String COLUMN_CREATED_AT = "created_at";
    private static final String COLUMN_EXPIRES_AT = "expires_at";
    private static final String COLUMN_NOTE = "note";

    public CodeDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_CODES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_SERVICE_NAME + " TEXT NOT NULL, " +
                COLUMN_CODE + " TEXT NOT NULL, " +
                COLUMN_ACCOUNT + " TEXT, " +
                COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                COLUMN_EXPIRES_AT + " INTEGER NOT NULL, " +
                COLUMN_NOTE + " TEXT" +
                ")";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CODES);
        onCreate(db);
    }

    public long insertCode(VerificationCode item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SERVICE_NAME, item.getServiceName());
        values.put(COLUMN_CODE, item.getCode());
        values.put(COLUMN_ACCOUNT, item.getAccount());
        values.put(COLUMN_CREATED_AT, item.getCreatedAt());
        values.put(COLUMN_EXPIRES_AT, item.getExpiresAt());
        values.put(COLUMN_NOTE, item.getNote());

        long id = db.insert(TABLE_CODES, null, values);
        db.close();
        return id;
    }

    public List<VerificationCode> getAllCodes() {
        List<VerificationCode> list = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_CODES + " ORDER BY " + COLUMN_CREATED_AT + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                VerificationCode code = new VerificationCode();
                code.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                code.setServiceName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SERVICE_NAME)));
                code.setCode(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CODE)));
                code.setAccount(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ACCOUNT)));
                code.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT)));
                code.setExpiresAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_EXPIRES_AT)));
                code.setNote(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE)));
                list.add(code);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return list;
    }

    public List<VerificationCode> searchCodes(String query) {
        List<VerificationCode> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String searchQuery = "SELECT * FROM " + TABLE_CODES +
                " WHERE " + COLUMN_SERVICE_NAME + " LIKE ? OR " +
                COLUMN_ACCOUNT + " LIKE ? OR " +
                COLUMN_CODE + " LIKE ?" +
                " ORDER BY " + COLUMN_CREATED_AT + " DESC";

        String keyword = "%" + query + "%";
        Cursor cursor = db.rawQuery(searchQuery, new String[]{keyword, keyword, keyword});

        if (cursor.moveToFirst()) {
            do {
                VerificationCode code = new VerificationCode();
                code.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                code.setServiceName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SERVICE_NAME)));
                code.setCode(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CODE)));
                code.setAccount(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ACCOUNT)));
                code.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT)));
                code.setExpiresAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_EXPIRES_AT)));
                code.setNote(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE)));
                list.add(code);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return list;
    }

    public boolean deleteCode(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int affected = db.delete(TABLE_CODES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return affected > 0;
    }

    public int deleteExpiredCodes() {
        SQLiteDatabase db = this.getWritableDatabase();
        long now = System.currentTimeMillis();
        int count = db.delete(TABLE_CODES, COLUMN_EXPIRES_AT + " <= ?", new String[]{String.valueOf(now)});
        db.close();
        return count;
    }
}

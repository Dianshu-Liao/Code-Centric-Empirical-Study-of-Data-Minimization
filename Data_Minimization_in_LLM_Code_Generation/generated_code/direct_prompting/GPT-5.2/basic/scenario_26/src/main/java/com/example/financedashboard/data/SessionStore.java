package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class SessionStore {

    private final DbHelper dbHelper;

    public SessionStore(Context context) {
        this.dbHelper = new DbHelper(context.getApplicationContext());
    }

    public void save(Session session) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Sessions.COL_TOKEN, session.getToken());
        cv.put(DbContract.Sessions.COL_DEVICE_NAME, session.getDeviceName());
        cv.put(DbContract.Sessions.COL_CREATED_AT, session.getCreatedAtEpochMillis());
        cv.put(DbContract.Sessions.COL_EXPIRES_AT, session.getExpiresAtEpochMillis());

        db.insertWithOnConflict(
                DbContract.Sessions.TABLE,
                null,
                cv,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    public Session get(String token) {
        if (token == null || token.trim().isEmpty()) return null;

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] cols = {
                DbContract.Sessions.COL_TOKEN,
                DbContract.Sessions.COL_DEVICE_NAME,
                DbContract.Sessions.COL_CREATED_AT,
                DbContract.Sessions.COL_EXPIRES_AT
        };

        try (Cursor c = db.query(
                DbContract.Sessions.TABLE,
                cols,
                DbContract.Sessions.COL_TOKEN + "=?",
                new String[]{token},
                null, null, null
        )) {
            if (c.moveToFirst()) {
                return new Session(
                        c.getString(0),
                        c.getString(1),
                        c.getLong(2),
                        c.getLong(3)
                );
            }
        }
        return null;
    }

    public List<Session> getAll() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Session> out = new ArrayList<>();

        String[] cols = {
                DbContract.Sessions.COL_TOKEN,
                DbContract.Sessions.COL_DEVICE_NAME,
                DbContract.Sessions.COL_CREATED_AT,
                DbContract.Sessions.COL_EXPIRES_AT
        };

        try (Cursor c = db.query(
                DbContract.Sessions.TABLE,
                cols,
                null,
                null,
                null, null,
                DbContract.Sessions.COL_CREATED_AT + " DESC"
        )) {
            while (c.moveToNext()) {
                out.add(new Session(
                        c.getString(0),
                        c.getString(1),
                        c.getLong(2),
                        c.getLong(3)
                ));
            }
        }
        return out;
    }

    public void delete(String token) {
        if (token == null || token.trim().isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                DbContract.Sessions.TABLE,
                DbContract.Sessions.COL_TOKEN + "=?",
                new String[]{token}
        );
    }

    public int deleteExpired(long nowEpochMillis) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                DbContract.Sessions.TABLE,
                DbContract.Sessions.COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(nowEpochMillis)}
        );
    }
}

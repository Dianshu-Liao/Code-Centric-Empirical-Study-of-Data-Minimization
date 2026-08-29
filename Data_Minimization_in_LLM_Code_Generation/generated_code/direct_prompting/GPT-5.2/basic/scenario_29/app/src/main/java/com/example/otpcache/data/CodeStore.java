package com.example.otpcache.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class CodeStore {

    private final CodeDbHelper helper;

    public CodeStore(Context context) {
        this.helper = new CodeDbHelper(context);
    }

    public long add(String label, String code, long ttlMillis) {
        long now = System.currentTimeMillis();
        long expires = now + Math.max(1, ttlMillis);

        ContentValues cv = new ContentValues();
        cv.put(CodeDbHelper.COL_LABEL, label);
        cv.put(CodeDbHelper.COL_CODE, code);
        cv.put(CodeDbHelper.COL_CREATED_AT, now);
        cv.put(CodeDbHelper.COL_EXPIRES_AT, expires);

        SQLiteDatabase db = helper.getWritableDatabase();
        return db.insert(CodeDbHelper.TABLE, null, cv);
    }

    public List<CodeEntry> listActive() {
        purgeExpired();

        long now = System.currentTimeMillis();
        SQLiteDatabase db = helper.getReadableDatabase();

        String[] cols = {
                CodeDbHelper.COL_ID,
                CodeDbHelper.COL_LABEL,
                CodeDbHelper.COL_CODE,
                CodeDbHelper.COL_CREATED_AT,
                CodeDbHelper.COL_EXPIRES_AT
        };

        List<CodeEntry> out = new ArrayList<>();
        try (Cursor c = db.query(
                CodeDbHelper.TABLE,
                cols,
                CodeDbHelper.COL_EXPIRES_AT + " > ?",
                new String[]{String.valueOf(now)},
                null,
                null,
                CodeDbHelper.COL_EXPIRES_AT + " ASC"
        )) {
            while (c.moveToNext()) {
                out.add(new CodeEntry(
                        c.getLong(0),
                        c.isNull(1) ? "" : c.getString(1),
                        c.getString(2),
                        c.getLong(3),
                        c.getLong(4)
                ));
            }
        }
        return out;
    }

    public int delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(CodeDbHelper.TABLE, CodeDbHelper.COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public int purgeExpired() {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(CodeDbHelper.TABLE, CodeDbHelper.COL_EXPIRES_AT + " <= ?", new String[]{String.valueOf(now)});
    }

    public void clearAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(CodeDbHelper.TABLE, null, null);
    }
}

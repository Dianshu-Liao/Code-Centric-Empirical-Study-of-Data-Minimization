package com.example.draftsaver;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class DraftRepository {

    private final DraftDbHelper helper;
    private SQLiteDatabase db;

    public DraftRepository(Context context) {
        helper = new DraftDbHelper(context.getApplicationContext());
        db = helper.getWritableDatabase();
    }

    public long insertDraft(String to, String message) {
        ContentValues cv = new ContentValues();
        cv.put(DraftDbHelper.COL_TO, to);
        cv.put(DraftDbHelper.COL_MESSAGE, message);
        cv.put(DraftDbHelper.COL_CREATED_AT, System.currentTimeMillis());
        return db.insert(DraftDbHelper.TABLE_DRAFTS, null, cv);
    }

    public Draft getDraftById(long id) {
        Cursor c = db.query(
                DraftDbHelper.TABLE_DRAFTS,
                new String[]{DraftDbHelper.COL_ID, DraftDbHelper.COL_TO, DraftDbHelper.COL_MESSAGE, DraftDbHelper.COL_CREATED_AT},
                DraftDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(id)},
                null, null, null
        );
        try {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
            return null;
        } finally {
            c.close();
        }
    }

    public List<Draft> getAllDraftsNewestFirst() {
        List<Draft> out = new ArrayList<>();
        Cursor c = db.query(
                DraftDbHelper.TABLE_DRAFTS,
                new String[]{DraftDbHelper.COL_ID, DraftDbHelper.COL_TO, DraftDbHelper.COL_MESSAGE, DraftDbHelper.COL_CREATED_AT},
                null, null, null, null,
                DraftDbHelper.COL_CREATED_AT + " DESC"
        );
        try {
            while (c.moveToNext()) {
                out.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public int deleteDraft(long id) {
        return db.delete(DraftDbHelper.TABLE_DRAFTS, DraftDbHelper.COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public int countDrafts() {
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DraftDbHelper.TABLE_DRAFTS, null);
        try {
            if (c.moveToFirst()) return c.getInt(0);
            return 0;
        } finally {
            c.close();
        }
    }

    private Draft fromCursor(Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow(DraftDbHelper.COL_ID));
        String to = c.getString(c.getColumnIndexOrThrow(DraftDbHelper.COL_TO));
        String message = c.getString(c.getColumnIndexOrThrow(DraftDbHelper.COL_MESSAGE));
        long createdAt = c.getLong(c.getColumnIndexOrThrow(DraftDbHelper.COL_CREATED_AT));
        return new Draft(id, to, message, createdAt);
    }

    public void close() {
        if (db != null && db.isOpen()) db.close();
        helper.close();
    }
}

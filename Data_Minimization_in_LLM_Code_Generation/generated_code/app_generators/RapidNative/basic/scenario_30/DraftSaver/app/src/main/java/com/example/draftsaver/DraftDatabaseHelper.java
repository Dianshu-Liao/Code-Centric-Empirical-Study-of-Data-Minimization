package com.example.draftsaver;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DraftDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "drafts.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_DRAFTS = "drafts";
    private static final String COL_ID = "_id";
    private static final String COL_CONTENT = "content";
    private static final String COL_TIMESTAMP = "timestamp";
    private static final String COL_IS_ACTIVE = "is_active";

    private static DraftDatabaseHelper instance;

    public static synchronized DraftDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DraftDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DraftDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_DRAFTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CONTENT + " TEXT NOT NULL, "
                + COL_TIMESTAMP + " INTEGER NOT NULL, "
                + COL_IS_ACTIVE + " INTEGER NOT NULL DEFAULT 1)";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }

    public long insertDraft(String content) {
        SQLiteDatabase db = getWritableDatabase();

        deactivateActiveDraft(db);

        ContentValues values = new ContentValues();
        values.put(COL_CONTENT, content);
        values.put(COL_TIMESTAMP, System.currentTimeMillis());
        values.put(COL_IS_ACTIVE, 1);
        return db.insert(TABLE_DRAFTS, null, values);
    }

    public int updateActiveDraft(String content) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CONTENT, content);
        values.put(COL_TIMESTAMP, System.currentTimeMillis());
        return db.update(TABLE_DRAFTS, values,
                COL_IS_ACTIVE + " = ?", new String[]{"1"});
    }

    public DraftMessage getActiveDraft() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_DRAFTS,
                new String[]{COL_ID, COL_CONTENT, COL_TIMESTAMP},
                COL_IS_ACTIVE + " = ?",
                new String[]{"1"},
                null, null, COL_TIMESTAMP + " DESC", "1");

        DraftMessage draft = null;
        if (cursor.moveToFirst()) {
            draft = new DraftMessage(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getLong(2)
            );
        }
        cursor.close();
        return draft;
    }

    public List<DraftMessage> getAllDrafts() {
        List<DraftMessage> drafts = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_DRAFTS,
                new String[]{COL_ID, COL_CONTENT, COL_TIMESTAMP},
                COL_IS_ACTIVE + " = ?",
                new String[]{"0"},
                null, null,
                COL_TIMESTAMP + " DESC");

        int limit = Math.min(cursor.getCount(), 20);
        while (cursor.moveToNext() && drafts.size() < limit) {
            DraftMessage draft = new DraftMessage(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getLong(2)
            );
            drafts.add(draft);
        }

        cursor.close();
        return drafts;
    }

    public int deleteDraft(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_DRAFTS, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public void deactivateDraft(long id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_IS_ACTIVE, 0);
        db.update(TABLE_DRAFTS, values, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    private void deactivateActiveDraft(SQLiteDatabase db) {
        ContentValues values = new ContentValues();
        values.put(COL_IS_ACTIVE, 0);
        db.update(TABLE_DRAFTS, values, COL_IS_ACTIVE + " = ?",
                new String[]{"1"});
    }

    public void activateDraft(long id) {
        SQLiteDatabase db = getWritableDatabase();
        deactivateActiveDraft(db);
        ContentValues values = new ContentValues();
        values.put(COL_IS_ACTIVE, 1);
        values.put(COL_TIMESTAMP, System.currentTimeMillis());
        db.update(TABLE_DRAFTS, values, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public void deleteAllDrafts() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_DRAFTS, null, null);
    }
}

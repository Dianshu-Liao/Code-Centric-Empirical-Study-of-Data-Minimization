package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "drafts_db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_DRAFTS = "drafts";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_RECIPIENT = "recipient";
    public static final String COLUMN_SUBJECT = "subject";
    public static final String COLUMN_BODY = "body";
    public static final String COLUMN_TIMESTAMP = "timestamp";
    public static final String COLUMN_CATEGORY = "category";

    private static final String CREATE_TABLE_DRAFTS =
            "CREATE TABLE " + TABLE_DRAFTS + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_RECIPIENT + " TEXT, " +
                    COLUMN_SUBJECT + " TEXT, " +
                    COLUMN_BODY + " TEXT, " +
                    COLUMN_TIMESTAMP + " INTEGER, " +
                    COLUMN_CATEGORY + " TEXT" +
                    ");";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_DRAFTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }

    public long insertDraft(DraftMessage draft) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_RECIPIENT, draft.getRecipient());
        values.put(COLUMN_SUBJECT, draft.getSubject());
        values.put(COLUMN_BODY, draft.getBody());
        values.put(COLUMN_TIMESTAMP, draft.getTimestamp());
        values.put(COLUMN_CATEGORY, draft.getCategory());

        long id = db.insert(TABLE_DRAFTS, null, values);
        db.close();
        return id;
    }

    public int updateDraft(DraftMessage draft) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_RECIPIENT, draft.getRecipient());
        values.put(COLUMN_SUBJECT, draft.getSubject());
        values.put(COLUMN_BODY, draft.getBody());
        values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());
        values.put(COLUMN_CATEGORY, draft.getCategory());

        int rows = db.update(TABLE_DRAFTS, values, COLUMN_ID + " = ?",
                new String[]{String.valueOf(draft.getId())});
        db.close();
        return rows;
    }

    public void deleteDraft(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_DRAFTS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    public DraftMessage getDraft(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_DRAFTS,
                new String[]{COLUMN_ID, COLUMN_RECIPIENT, COLUMN_SUBJECT, COLUMN_BODY, COLUMN_TIMESTAMP, COLUMN_CATEGORY},
                COLUMN_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null, null);

        DraftMessage draft = null;
        if (cursor != null && cursor.moveToFirst()) {
            draft = new DraftMessage(
                    cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_RECIPIENT)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BODY)),
                    cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY))
            );
            cursor.close();
        }
        db.close();
        return draft;
    }

    public List<DraftMessage> getAllDrafts() {
        List<DraftMessage> draftList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_DRAFTS + " ORDER " + COLUMN_TIMESTAMP + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                DraftMessage draft = new DraftMessage(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_RECIPIENT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BODY)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY))
                );
                draftList.add(draft);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return draftList;
    }

    public List<DraftMessage> searchDrafts(String query) {
        List<DraftMessage> draftList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selection = COLUMN_RECIPIENT + " LIKE ? OR " +
                COLUMN_SUBJECT + " LIKE ? OR " +
                COLUMN_BODY + " LIKE ?";
        String wildCardQuery = "%" + query + "%";
        String[] selectionArgs = new String[]{wildCardQuery, wildCardQuery, wildCardQuery};

        Cursor cursor = db.query(TABLE_DRAFTS, null, selection, selectionArgs, null, null, COLUMN_TIMESTAMP + " DESC");

        if (cursor.moveToFirst()) {
            do {
                DraftMessage draft = new DraftMessage(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_RECIPIENT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BODY)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY))
                );
                draftList.add(draft);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return draftList;
    }
}

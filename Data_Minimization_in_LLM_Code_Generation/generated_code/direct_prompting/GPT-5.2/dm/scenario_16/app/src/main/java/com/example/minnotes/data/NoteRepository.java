package com.example.minnotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class NoteRepository {

    private final DbHelper helper;

    public NoteRepository(Context context) {
        this.helper = new DbHelper(context.getApplicationContext());
    }

    public List<Note> listNotesForList() {
        SQLiteDatabase db = helper.getReadableDatabase();

        // Data minimization: explicit projection, bounded result size.
        String limit = "200";
        try (Cursor c = db.query(
                DbContract.Notes.TABLE,
                DbContract.Notes.PROJECTION_LIST,
                null,
                null,
                null,
                null,
                DbContract.Notes.COL_UPDATED_AT + " DESC",
                limit
        )) {
            List<Note> out = new ArrayList<>();
            int idIdx = c.getColumnIndexOrThrow(DbContract.Notes._ID);
            int titleIdx = c.getColumnIndexOrThrow(DbContract.Notes.COL_TITLE);
            int updatedIdx = c.getColumnIndexOrThrow(DbContract.Notes.COL_UPDATED_AT);

            while (c.moveToNext()) {
                long id = c.getLong(idIdx);
                String title = c.getString(titleIdx);
                long updated = c.getLong(updatedIdx);
                out.add(new Note(id, title, null, updated));
            }
            return out;
        }
    }

    public Note getNoteById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();

        // Data minimization: explicit projection + row predicate.
        String selection = DbContract.Notes._ID + "=?";
        String[] args = new String[] { String.valueOf(id) };

        try (Cursor c = db.query(
                DbContract.Notes.TABLE,
                DbContract.Notes.PROJECTION_EDIT,
                selection,
                args,
                null,
                null,
                null,
                "1"
        )) {
            if (!c.moveToFirst()) return null;

            int idIdx = c.getColumnIndexOrThrow(DbContract.Notes._ID);
            int titleIdx = c.getColumnIndexOrThrow(DbContract.Notes.COL_TITLE);
            int bodyIdx = c.getColumnIndexOrThrow(DbContract.Notes.COL_BODY);
            int updatedIdx = c.getColumnIndexOrThrow(DbContract.Notes.COL_UPDATED_AT);

            return new Note(
                    c.getLong(idIdx),
                    c.getString(titleIdx),
                    c.getString(bodyIdx),
                    c.getLong(updatedIdx)
            );
        }
    }

    public long insertNote(String title, String body) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Notes.COL_TITLE, title == null ? "" : title);
        cv.put(DbContract.Notes.COL_BODY, body == null ? "" : body);
        cv.put(DbContract.Notes.COL_UPDATED_AT, System.currentTimeMillis());
        return db.insert(DbContract.Notes.TABLE, null, cv);
    }

    public int updateNote(long id, String title, String body) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Notes.COL_TITLE, title == null ? "" : title);
        cv.put(DbContract.Notes.COL_BODY, body == null ? "" : body);
        cv.put(DbContract.Notes.COL_UPDATED_AT, System.currentTimeMillis());

        String where = DbContract.Notes._ID + "=?";
        String[] args = new String[] { String.valueOf(id) };
        return db.update(DbContract.Notes.TABLE, cv, where, args);
    }

    public int deleteNoteById(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        String where = DbContract.Notes._ID + "=?";
        String[] args = new String[] { String.valueOf(id) };
        return db.delete(DbContract.Notes.TABLE, where, args);
    }
}

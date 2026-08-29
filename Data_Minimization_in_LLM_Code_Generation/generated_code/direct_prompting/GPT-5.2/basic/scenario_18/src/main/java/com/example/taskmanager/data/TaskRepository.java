package com.example.taskmanager.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {
    private final DbHelper dbHelper;

    public TaskRepository(Context context) {
        this.dbHelper = new DbHelper(context.getApplicationContext());
    }

    public long insert(Task t) {
        long now = System.currentTimeMillis();
        if (t.createdAtMillis == 0) t.createdAtMillis = now;
        t.updatedAtMillis = now;

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = toValues(t, false);
        long id = db.insert(DbContract.Tasks.TABLE, null, cv);
        t.id = id;
        return id;
    }

    public boolean update(Task t) {
        t.updatedAtMillis = System.currentTimeMillis();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = toValues(t, true);
        int rows = db.update(DbContract.Tasks.TABLE, cv, DbContract.Tasks._ID + "=?",
                new String[]{String.valueOf(t.id)});
        return rows > 0;
    }

    public boolean delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(DbContract.Tasks.TABLE, DbContract.Tasks._ID + "=?",
                new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public Task getById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(DbContract.Tasks.TABLE, null, DbContract.Tasks._ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        try {
            if (c.moveToFirst()) return fromCursor(c);
            return null;
        } finally {
            c.close();
        }
    }

    public List<Task> listAll(boolean includeCompleted) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = includeCompleted ? null : (DbContract.Tasks.COL_COMPLETED + "=0");
        String orderBy = DbContract.Tasks.COL_COMPLETED + " ASC, " +
                "CASE WHEN " + DbContract.Tasks.COL_DUE_AT + "=0 THEN 1 ELSE 0 END ASC, " +
                DbContract.Tasks.COL_DUE_AT + " ASC, " +
                DbContract.Tasks.COL_CREATED_AT + " DESC";

        Cursor c = db.query(DbContract.Tasks.TABLE, null, selection, null, null, null, orderBy);
        try {
            List<Task> out = new ArrayList<>();
            while (c.moveToNext()) out.add(fromCursor(c));
            return out;
        } finally {
            c.close();
        }
    }

    public List<Task> listWithFutureReminders() {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sel = DbContract.Tasks.COL_REMIND_AT + ">? AND " + DbContract.Tasks.COL_COMPLETED + "=0";
        Cursor c = db.query(DbContract.Tasks.TABLE, null, sel,
                new String[]{String.valueOf(now)}, null, null, DbContract.Tasks.COL_REMIND_AT + " ASC");
        try {
            List<Task> out = new ArrayList<>();
            while (c.moveToNext()) out.add(fromCursor(c));
            return out;
        } finally {
            c.close();
        }
    }

    private static ContentValues toValues(Task t, boolean forUpdate) {
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Tasks.COL_TITLE, t.title);
        cv.put(DbContract.Tasks.COL_NOTES, t.notes);
        cv.put(DbContract.Tasks.COL_DUE_AT, t.dueAtMillis);
        cv.put(DbContract.Tasks.COL_REMIND_AT, t.remindAtMillis);
        cv.put(DbContract.Tasks.COL_COMPLETED, t.completed ? 1 : 0);
        if (!forUpdate) cv.put(DbContract.Tasks.COL_CREATED_AT, t.createdAtMillis);
        cv.put(DbContract.Tasks.COL_UPDATED_AT, t.updatedAtMillis);
        return cv;
    }

    private static Task fromCursor(Cursor c) {
        Task t = new Task();
        t.id = c.getLong(c.getColumnIndexOrThrow(DbContract.Tasks._ID));
        t.title = c.getString(c.getColumnIndexOrThrow(DbContract.Tasks.COL_TITLE));
        t.notes = c.getString(c.getColumnIndexOrThrow(DbContract.Tasks.COL_NOTES));
        t.dueAtMillis = c.getLong(c.getColumnIndexOrThrow(DbContract.Tasks.COL_DUE_AT));
        t.remindAtMillis = c.getLong(c.getColumnIndexOrThrow(DbContract.Tasks.COL_REMIND_AT));
        t.completed = c.getInt(c.getColumnIndexOrThrow(DbContract.Tasks.COL_COMPLETED)) == 1;
        t.createdAtMillis = c.getLong(c.getColumnIndexOrThrow(DbContract.Tasks.COL_CREATED_AT));
        t.updatedAtMillis = c.getLong(c.getColumnIndexOrThrow(DbContract.Tasks.COL_UPDATED_AT));
        return t;
    }
}

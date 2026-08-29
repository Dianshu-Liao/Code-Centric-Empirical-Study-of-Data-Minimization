package com.example.taskmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class TaskDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "taskmanager.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_TASKS = "tasks";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_DESCRIPTION = "description";
    private static final String COL_PRIORITY = "priority";
    private static final String COL_DUE_DATE = "due_date";
    private static final String COL_REMINDER = "reminder";
    private static final String COL_COMPLETED = "completed";
    private static final String COL_CREATED_AT = "created_at";
    private static final String COL_COMPLETED_AT = "completed_at";

    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_TASKS + " (" +
            COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COL_TITLE + " TEXT NOT NULL, " +
            COL_DESCRIPTION + " TEXT, " +
            COL_PRIORITY + " INTEGER NOT NULL DEFAULT 0, " +
            COL_DUE_DATE + " INTEGER NOT NULL DEFAULT 0, " +
            COL_REMINDER + " INTEGER NOT NULL DEFAULT 0, " +
            COL_COMPLETED + " INTEGER NOT NULL DEFAULT 0, " +
            COL_CREATED_AT + " INTEGER NOT NULL, " +
            COL_COMPLETED_AT + " INTEGER NOT NULL DEFAULT 0" +
            ")";

    public TaskDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
    }

    // --- CRUD Operations ---

    public long insertTask(Task task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = taskToContentValues(task);
        long id = db.insert(TABLE_TASKS, null, values);
        db.close();
        return id;
    }

    public int updateTask(Task task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = taskToContentValues(task);
        int rows = db.update(TABLE_TASKS, values, COL_ID + " = ?",
                new String[]{String.valueOf(task.getId())});
        db.close();
        return rows;
    }

    public int deleteTask(long taskId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_TASKS, COL_ID + " = ?",
                new String[]{String.valueOf(taskId)});
        db.close();
        return rows;
    }

    public Task getTaskById(long taskId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_TASKS, null,
                COL_ID + " = ?", new String[]{String.valueOf(taskId)},
                null, null, null);
        Task task = null;
        if (cursor != null && cursor.moveToFirst()) {
            task = cursorToTask(cursor);
            cursor.close();
        }
        db.close();
        return task;
    }

    public List<Task> getAllTasks(boolean includeCompleted) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String selection = includeCompleted ? null : COL_COMPLETED + " = 0";
        String orderBy = COL_PRIORITY + " DESC, " + COL_DUE_DATE + " ASC, " + COL_CREATED_AT + " DESC";

        Cursor cursor = db.query(TABLE_TASKS, null, selection, null,
                null, null, orderBy);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                tasks.add(cursorToTask(cursor));
            }
            cursor.close();
        }
        db.close();
        return tasks;
    }

    public List<Task> getTasksWithReminders() {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String selection = COL_REMINDER + " > 0 AND " + COL_COMPLETED + " = 0";
        Cursor cursor = db.query(TABLE_TASKS, null, selection, null,
                null, null, null);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                tasks.add(cursorToTask(cursor));
            }
            cursor.close();
        }
        db.close();
        return tasks;
    }

    public int getPendingTaskCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_COMPLETED + " = 0", null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        db.close();
        return count;
    }

    // --- Conversion helpers ---

    private ContentValues taskToContentValues(Task task) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, task.getTitle());
        values.put(COL_DESCRIPTION, task.getDescription());
        values.put(COL_PRIORITY, task.getPriority());
        values.put(COL_DUE_DATE, task.getDueDateMillis());
        values.put(COL_REMINDER, task.getReminderMillis());
        values.put(COL_COMPLETED, task.isCompleted() ? 1 : 0);
        values.put(COL_CREATED_AT, task.getCreatedAtMillis());
        values.put(COL_COMPLETED_AT, task.getCompletedAtMillis());
        return values;
    }

    private Task cursorToTask(Cursor cursor) {
        Task task = new Task();
        task.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)));
        task.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)));
        task.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)));
        task.setPriority(cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRIORITY)));
        task.setDueDateMillis(cursor.getLong(cursor.getColumnIndexOrThrow(COL_DUE_DATE)));
        task.setReminderMillis(cursor.getLong(cursor.getColumnIndexOrThrow(COL_REMINDER)));
        task.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(COL_COMPLETED)) == 1);
        task.setCreatedAtMillis(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
        task.setCompletedAtMillis(cursor.getLong(cursor.getColumnIndexOrThrow(COL_COMPLETED_AT)));
        return task;
    }
}

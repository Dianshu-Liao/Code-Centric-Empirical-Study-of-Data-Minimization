package com.example.taskmanager.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.taskmanager.db.TaskContract.TaskEntry;
import com.example.taskmanager.model.Task;

import java.util.ArrayList;
import java.util.List;

/**
 * Data access object exposing CRUD operations for {@link Task} records.
 */
public class TaskDao {

    public static final String SORT_BY_CREATED = "created";
    public static final String SORT_BY_DUE_DATE = "due";
    public static final String SORT_BY_PRIORITY = "priority";

    private final TaskDbHelper dbHelper;

    public TaskDao(Context context) {
        this.dbHelper = new TaskDbHelper(context.getApplicationContext());
    }

    private ContentValues toValues(Task task) {
        ContentValues values = new ContentValues();
        values.put(TaskEntry.COLUMN_TITLE, task.getTitle());
        values.put(TaskEntry.COLUMN_DESCRIPTION, task.getDescription());
        values.put(TaskEntry.COLUMN_PRIORITY, task.getPriority());
        values.put(TaskEntry.COLUMN_DUE_DATE, task.getDueDate());
        values.put(TaskEntry.COLUMN_REMINDER_TIME, task.getReminderTime());
        values.put(TaskEntry.COLUMN_COMPLETED, task.isCompleted() ? 1 : 0);
        values.put(TaskEntry.COLUMN_CREATED_AT, task.getCreatedAt());
        return values;
    }

    private Task fromCursor(Cursor c) {
        Task task = new Task();
        task.setId(c.getLong(c.getColumnIndexOrThrow(TaskEntry._ID)));
        task.setTitle(c.getString(c.getColumnIndexOrThrow(TaskEntry.COLUMN_TITLE)));
        task.setDescription(c.getString(c.getColumnIndexOrThrow(TaskEntry.COLUMN_DESCRIPTION)));
        task.setPriority(c.getInt(c.getColumnIndexOrThrow(TaskEntry.COLUMN_PRIORITY)));
        task.setDueDate(c.getLong(c.getColumnIndexOrThrow(TaskEntry.COLUMN_DUE_DATE)));
        task.setReminderTime(c.getLong(c.getColumnIndexOrThrow(TaskEntry.COLUMN_REMINDER_TIME)));
        task.setCompleted(c.getInt(c.getColumnIndexOrThrow(TaskEntry.COLUMN_COMPLETED)) == 1);
        task.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(TaskEntry.COLUMN_CREATED_AT)));
        return task;
    }

    /** Inserts a new task and returns its generated id. */
    public long insert(Task task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insert(TaskEntry.TABLE_NAME, null, toValues(task));
        task.setId(id);
        return id;
    }

    /** Updates an existing task. */
    public int update(Task task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.update(
                TaskEntry.TABLE_NAME,
                toValues(task),
                TaskEntry._ID + " = ?",
                new String[]{String.valueOf(task.getId())});
    }

    /** Deletes a task by id. */
    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                TaskEntry.TABLE_NAME,
                TaskEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /** Toggles the completed flag of a task. */
    public int setCompleted(long id, boolean completed) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(TaskEntry.COLUMN_COMPLETED, completed ? 1 : 0);
        return db.update(
                TaskEntry.TABLE_NAME,
                values,
                TaskEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /** Loads a single task by id, or null if not found. */
    public Task getById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(
                TaskEntry.TABLE_NAME,
                null,
                TaskEntry._ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null);
        Task task = null;
        try {
            if (c.moveToFirst()) {
                task = fromCursor(c);
            }
        } finally {
            c.close();
        }
        return task;
    }

    /** Returns all tasks ordered according to the given sort key. */
    public List<Task> getAll(String sortKey) {
        String orderBy;
        switch (sortKey == null ? "" : sortKey) {
            case SORT_BY_DUE_DATE:
                // Tasks with no due date (0) go last.
                orderBy = TaskEntry.COLUMN_COMPLETED + " ASC, " +
                        "CASE WHEN " + TaskEntry.COLUMN_DUE_DATE + " = 0 THEN 1 ELSE 0 END ASC, " +
                        TaskEntry.COLUMN_DUE_DATE + " ASC";
                break;
            case SORT_BY_PRIORITY:
                orderBy = TaskEntry.COLUMN_COMPLETED + " ASC, " +
                        TaskEntry.COLUMN_PRIORITY + " DESC, " +
                        TaskEntry.COLUMN_CREATED_AT + " DESC";
                break;
            case SORT_BY_CREATED:
            default:
                orderBy = TaskEntry.COLUMN_COMPLETED + " ASC, " +
                        TaskEntry.COLUMN_CREATED_AT + " DESC";
                break;
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(
                TaskEntry.TABLE_NAME,
                null, null, null, null, null, orderBy);

        List<Task> tasks = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                tasks.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return tasks;
    }

    /** Returns all tasks that have a reminder set in the future. */
    public List<Task> getTasksWithActiveReminders() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(
                TaskEntry.TABLE_NAME,
                null,
                TaskEntry.COLUMN_REMINDER_TIME + " > 0 AND " + TaskEntry.COLUMN_COMPLETED + " = 0",
                null, null, null, null);

        List<Task> tasks = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                tasks.add(fromCursor(c));
            }
        } finally {
            c.close();
        }
        return tasks;
    }
}

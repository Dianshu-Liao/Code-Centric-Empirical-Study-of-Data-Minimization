package com.example.taskmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {
    private final TaskDbHelper dbHelper;

    public TaskRepository(Context context) {
        dbHelper = new TaskDbHelper(context.getApplicationContext());
    }

    public long insertTask(String title, String notes, long dueAtMillis, long remindAtMillis) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(TaskDbHelper.COL_TITLE, title);
        values.put(TaskDbHelper.COL_NOTES, notes);
        values.put(TaskDbHelper.COL_DUE_AT, dueAtMillis);
        values.put(TaskDbHelper.COL_REMIND_AT, remindAtMillis);
        values.put(TaskDbHelper.COL_COMPLETED, 0);
        return db.insert(TaskDbHelper.TABLE_TASKS, null, values);
    }

    public List<Task> getAllTasks() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Task> tasks = new ArrayList<>();
        Cursor cursor = db.query(
                TaskDbHelper.TABLE_TASKS,
                null,
                null,
                null,
                null,
                null,
                TaskDbHelper.COL_COMPLETED + " ASC, " + TaskDbHelper.COL_DUE_AT + " ASC"
        );
        try {
            int idCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_ID);
            int titleCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_TITLE);
            int notesCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_NOTES);
            int dueCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_DUE_AT);
            int remindCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_REMIND_AT);
            int completedCol = cursor.getColumnIndexOrThrow(TaskDbHelper.COL_COMPLETED);
            while (cursor.moveToNext()) {
                Task task = new Task(
                        cursor.getLong(idCol),
                        cursor.getString(titleCol),
                        cursor.getString(notesCol),
                        cursor.getLong(dueCol),
                        cursor.getLong(remindCol),
                        cursor.getInt(completedCol) == 1
                );
                tasks.add(task);
            }
        } finally {
            cursor.close();
        }
        return tasks;
    }

    public void markCompleted(long taskId, boolean completed) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(TaskDbHelper.COL_COMPLETED, completed ? 1 : 0);
        db.update(
                TaskDbHelper.TABLE_TASKS,
                values,
                TaskDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(taskId)}
        );
    }

    public void deleteTask(long taskId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                TaskDbHelper.TABLE_TASKS,
                TaskDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(taskId)}
        );
    }
}

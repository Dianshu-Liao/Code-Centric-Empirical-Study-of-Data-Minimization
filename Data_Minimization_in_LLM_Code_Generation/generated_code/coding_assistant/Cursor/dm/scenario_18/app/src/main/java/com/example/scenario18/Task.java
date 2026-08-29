package com.example.scenario18;

import android.database.Cursor;

public class Task {
    public long id;
    public String title;
    public String note;
    public long dueAtMillis;
    public long reminderAtMillis;
    public boolean completed;
    public long updatedAtMillis;

    public static Task fromCursor(Cursor cursor) {
        Task task = new Task();
        task.id = cursor.getLong(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry._ID));
        task.title = cursor.getString(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_TITLE));
        task.note = cursor.getString(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_NOTE));
        task.dueAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS));
        task.reminderAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS));
        task.completed = cursor.getInt(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_IS_COMPLETED)) == 1;
        task.updatedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS));
        return task;
    }
}

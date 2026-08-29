package com.example.scenario18;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {
    private static final String[] TASK_LIST_PROJECTION = new String[] {
            TaskContract.TaskEntry._ID,
            TaskContract.TaskEntry.COLUMN_TITLE,
            TaskContract.TaskEntry.COLUMN_NOTE,
            TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS,
            TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS,
            TaskContract.TaskEntry.COLUMN_IS_COMPLETED,
            TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS
    };

    private final ContentResolver contentResolver;

    public TaskRepository(Context context) {
        this.contentResolver = context.getContentResolver();
    }

    public long createTask(String title, String note, long dueAtMillis, long reminderAtMillis) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(TaskContract.TaskEntry.COLUMN_TITLE, title);
        values.put(TaskContract.TaskEntry.COLUMN_NOTE, note);
        values.put(TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS, dueAtMillis);
        values.put(TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS, reminderAtMillis);
        values.put(TaskContract.TaskEntry.COLUMN_IS_COMPLETED, 0);
        values.put(TaskContract.TaskEntry.COLUMN_CREATED_AT_MILLIS, now);
        values.put(TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS, now);
        values.put(TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS, 0);
        Uri inserted = contentResolver.insert(TaskContract.TaskEntry.CONTENT_URI, values);
        return inserted != null ? ContentUris.parseId(inserted) : -1L;
    }

    public List<Task> listRecentTasks(int limit) {
        Uri uri = TaskContract.TaskEntry.CONTENT_URI.buildUpon()
                .appendQueryParameter("limit", String.valueOf(limit))
                .build();
        List<Task> tasks = new ArrayList<>();
        try (Cursor cursor = contentResolver.query(
                uri,
                TASK_LIST_PROJECTION,
                TaskContract.TaskEntry.COLUMN_IS_COMPLETED + " IN (?,?)",
                new String[]{"0", "1"},
                TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS + " DESC")) {
            if (cursor == null) {
                return tasks;
            }
            while (cursor.moveToNext()) {
                tasks.add(Task.fromCursor(cursor));
            }
        }
        return tasks;
    }

    public void markCompleted(long taskId, boolean completed) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(TaskContract.TaskEntry.COLUMN_IS_COMPLETED, completed ? 1 : 0);
        values.put(TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS, now);
        values.put(TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS, completed ? now : 0);
        Uri uri = ContentUris.withAppendedId(TaskContract.TaskEntry.CONTENT_URI, taskId);
        contentResolver.update(uri, values, null, null);
    }

    public void deleteTask(long taskId) {
        Uri uri = ContentUris.withAppendedId(TaskContract.TaskEntry.CONTENT_URI, taskId);
        contentResolver.delete(uri, null, null);
    }

    public int purgeExpiredCompletedTasks(int retentionDays) {
        long now = System.currentTimeMillis();
        long cutoff = now - (retentionDays * 24L * 60L * 60L * 1000L);
        String selection = TaskContract.TaskEntry.COLUMN_IS_COMPLETED + "=? AND "
                + TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS + ">? AND "
                + TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS + "<?";
        String[] selectionArgs = new String[]{"1", "0", String.valueOf(cutoff)};
        return contentResolver.delete(TaskContract.TaskEntry.CONTENT_URI, selection, selectionArgs);
    }
}

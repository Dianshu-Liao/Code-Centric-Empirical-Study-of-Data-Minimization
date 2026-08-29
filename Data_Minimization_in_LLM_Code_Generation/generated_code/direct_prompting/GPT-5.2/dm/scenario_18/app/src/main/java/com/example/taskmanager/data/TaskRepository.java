package com.example.taskmanager.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

public class TaskRepository {

    // Data minimization: explicit projection; never SELECT *.
    private static final String[] PROJECTION_TASK = new String[] {
            "id", "title", "notes", "completed", "created_at", "reminder_at"
    };

    private final AppDatabase dbHelper;

    public TaskRepository(@NonNull AppDatabase dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long insertTask(@NonNull Task t) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", t.title);
        cv.put("notes", t.notes);
        cv.put("completed", t.completed ? 1 : 0);
        cv.put("created_at", t.createdAt);
        cv.put("reminder_at", t.reminderAt);
        return db.insertOrThrow("tasks", null, cv);
    }

    @NonNull
    public List<Task> listTasks(boolean includeCompleted) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = includeCompleted ? null : "completed = ?";
        String[] selectionArgs = includeCompleted ? null : new String[] { "0" };

        // Bound result size to minimize data processing.
        String orderBy = "created_at DESC";
        String limit = "200";

        try (Cursor c = db.query(
                "tasks",
                PROJECTION_TASK,
                selection,
                selectionArgs,
                null,
                null,
                orderBy,
                limit
        )) {
            List<Task> out = new ArrayList<>(c.getCount());
            while (c.moveToNext()) {
                out.add(readTask(c));
            }
            return out;
        }
    }

    public void setCompleted(long taskId, boolean completed) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("completed", completed ? 1 : 0);
        db.update("tasks", cv, "id = ?", new String[] { String.valueOf(taskId) });
    }

    public void updateTask(long taskId, @NonNull String title, String notes, long reminderAt) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("notes", notes);
        cv.put("reminder_at", reminderAt);
        db.update("tasks", cv, "id = ?", new String[] { String.valueOf(taskId) });
    }

    public void deleteTask(long taskId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete("tasks", "id = ?", new String[] { String.valueOf(taskId) });
    }

    @NonNull
    public List<Task> listDueReminders(long nowMillis) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Only tasks with reminder_at set and not completed, and due now.
        String selection = "completed = ? AND reminder_at > ? AND reminder_at <= ?";
        String[] args = new String[] { "0", "0", String.valueOf(nowMillis) };

        // Bound result size.
        String orderBy = "reminder_at ASC";
        String limit = "50";

        try (Cursor c = db.query(
                "tasks",
                PROJECTION_TASK,
                selection,
                args,
                null,
                null,
                orderBy,
                limit
        )) {
            List<Task> out = new ArrayList<>(c.getCount());
            while (c.moveToNext()) {
                out.add(readTask(c));
            }
            return out;
        }
    }

    public void clearReminder(long taskId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("reminder_at", 0);
        db.update("tasks", cv, "id = ?", new String[] { String.valueOf(taskId) });
    }

    public int deleteCompletedOlderThan(int days) {
        if (days <= 0) return 0;
        long cutoff = System.currentTimeMillis() - (long) days * 24L * 60L * 60L * 1000L;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete("tasks", "completed = ? AND created_at < ?", new String[] { "1", String.valueOf(cutoff) });
    }

    @NonNull
    private static Task readTask(@NonNull Cursor c) {
        Task t = new Task();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.title = c.getString(c.getColumnIndexOrThrow("title"));
        t.notes = c.isNull(c.getColumnIndexOrThrow("notes")) ? null : c.getString(c.getColumnIndexOrThrow("notes"));
        t.completed = c.getInt(c.getColumnIndexOrThrow("completed")) != 0;
        t.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        t.reminderAt = c.getLong(c.getColumnIndexOrThrow("reminder_at"));
        return t;
    }
}

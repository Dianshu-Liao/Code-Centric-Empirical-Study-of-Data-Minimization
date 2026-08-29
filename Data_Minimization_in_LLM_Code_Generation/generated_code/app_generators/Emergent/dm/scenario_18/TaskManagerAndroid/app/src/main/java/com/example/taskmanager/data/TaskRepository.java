package com.example.taskmanager.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.taskmanager.crypto.CryptoManager;
import com.example.taskmanager.crypto.SecureLog;
import com.example.taskmanager.data.TaskContract.TaskEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * Data access layer applying local-database minimization guidelines:
 *
 *  - Explicit column projections everywhere (never SELECT *).
 *  - SQLiteQueryBuilder with setProjectionMap() (column whitelist) and
 *    setStrict(true) to reject unsafe / injected columns.
 *  - Row-level predicates (selection) plus bounded result size (LIMIT).
 *  - Task notes are encrypted with AES-GCM (AndroidKeyStore) before storage
 *    and decrypted only on explicit single-row reads.
 */
public class TaskRepository {

    private static final String TAG = "TaskRepository";
    private static final int LIST_LIMIT = 100;
    private static final int REMINDER_LIMIT = 500;

    /** Minimal projection for the list screen — note ciphertext excluded. */
    private static final String[] LIST_PROJECTION = new String[] {
            TaskEntry._ID,
            TaskEntry.COL_TITLE,
            TaskEntry.COL_DUE_AT,
            TaskEntry.COL_REMINDER_AT,
            TaskEntry.COL_COMPLETED
    };

    private final TaskDbHelper helper;
    private final CryptoManager crypto;

    public TaskRepository(Context context) {
        this.helper = new TaskDbHelper(context);
        this.crypto = new CryptoManager();
    }

    public long insert(Task task) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(TaskEntry.COL_TITLE, task.title);
        values.put(TaskEntry.COL_NOTES, encryptNotes(task.notes));
        values.put(TaskEntry.COL_DUE_AT, task.dueAt);
        values.put(TaskEntry.COL_REMINDER_AT, task.reminderAt);
        values.put(TaskEntry.COL_COMPLETED, task.completed ? 1 : 0);
        values.put(TaskEntry.COL_CREATED_AT, task.createdAt);
        values.put(TaskEntry.COL_EXPIRES_AT, task.expiresAt);
        return db.insert(TaskEntry.TABLE, null, values);
    }

    /** Active (non-expired) tasks with a minimal projection, bounded by LIMIT. */
    public List<Task> listActive() {
        List<Task> results = new ArrayList<>();
        SQLiteQueryBuilder qb = newStrictBuilder();
        SQLiteDatabase db = helper.getReadableDatabase();

        String selection = TaskEntry.COL_EXPIRES_AT + " = 0 OR "
                + TaskEntry.COL_EXPIRES_AT + " > ?";
        String[] args = new String[] { String.valueOf(System.currentTimeMillis()) };
        String orderBy = TaskEntry.COL_COMPLETED + " ASC, " + TaskEntry.COL_DUE_AT + " ASC";

        Cursor cursor = qb.query(db, LIST_PROJECTION, selection, args,
                null, null, orderBy, String.valueOf(LIST_LIMIT));
        try {
            while (cursor.moveToNext()) {
                Task task = new Task();
                task.id = cursor.getLong(cursor.getColumnIndexOrThrow(TaskEntry._ID));
                task.title = cursor.getString(cursor.getColumnIndexOrThrow(TaskEntry.COL_TITLE));
                task.dueAt = cursor.getLong(cursor.getColumnIndexOrThrow(TaskEntry.COL_DUE_AT));
                task.reminderAt = cursor.getLong(cursor.getColumnIndexOrThrow(TaskEntry.COL_REMINDER_AT));
                task.completed = cursor.getInt(cursor.getColumnIndexOrThrow(TaskEntry.COL_COMPLETED)) == 1;
                results.add(task);
            }
        } finally {
            cursor.close();
        }
        return results;
    }

    /** Single-row note read: explicit projection, row predicate, LIMIT 1. */
    public String getNotes(long id) {
        SQLiteQueryBuilder qb = newStrictBuilder();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = qb.query(db, new String[] { TaskEntry.COL_NOTES },
                TaskEntry._ID + " = ?", new String[] { String.valueOf(id) },
                null, null, null, "1");
        try {
            if (cursor.moveToFirst()) {
                return decryptNotes(cursor.getString(0));
            }
            return "";
        } finally {
            cursor.close();
        }
    }

    /**
     * Marks completion and, when completing, stamps a retention deadline so the
     * row is auto-purged later (time-based expiry). Clearing completion removes
     * the deadline.
     */
    public void setCompleted(long id, boolean completed, long ttlMs) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(TaskEntry.COL_COMPLETED, completed ? 1 : 0);
        values.put(TaskEntry.COL_EXPIRES_AT,
                completed ? System.currentTimeMillis() + ttlMs : 0);
        db.update(TaskEntry.TABLE, values, TaskEntry._ID + " = ?",
                new String[] { String.valueOf(id) });
    }

    /** Tasks whose reminder is still in the future (used to reschedule on boot). */
    public List<Task> listWithFutureReminders() {
        List<Task> results = new ArrayList<>();
        SQLiteQueryBuilder qb = newStrictBuilder();
        SQLiteDatabase db = helper.getReadableDatabase();
        String[] projection = {
                TaskEntry._ID, TaskEntry.COL_TITLE, TaskEntry.COL_REMINDER_AT
        };
        Cursor cursor = qb.query(db, projection,
                TaskEntry.COL_REMINDER_AT + " > ?",
                new String[] { String.valueOf(System.currentTimeMillis()) },
                null, null, TaskEntry.COL_REMINDER_AT + " ASC",
                String.valueOf(REMINDER_LIMIT));
        try {
            while (cursor.moveToNext()) {
                Task task = new Task();
                task.id = cursor.getLong(0);
                task.title = cursor.getString(1);
                task.reminderAt = cursor.getLong(2);
                results.add(task);
            }
        } finally {
            cursor.close();
        }
        return results;
    }

    private SQLiteQueryBuilder newStrictBuilder() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TaskEntry.TABLE);
        qb.setProjectionMap(TaskContract.projectionMap()); // column whitelist
        qb.setStrict(true);                                // reject unsafe queries
        return qb;
    }

    private String encryptNotes(String plain) {
        if (plain == null || plain.isEmpty()) {
            return null;
        }
        try {
            return crypto.encrypt(plain);
        } catch (Exception e) {
            SecureLog.e(TAG, "note encrypt failed");
            return null;
        }
    }

    private String decryptNotes(String stored) {
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        try {
            return crypto.decrypt(stored);
        } catch (Exception e) {
            SecureLog.e(TAG, "note decrypt failed");
            return "";
        }
    }
}

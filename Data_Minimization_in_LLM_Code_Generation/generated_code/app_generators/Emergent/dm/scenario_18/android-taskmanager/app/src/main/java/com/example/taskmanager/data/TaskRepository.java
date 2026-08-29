package com.example.taskmanager.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data-access layer applying strict data-minimization to every query:
 *  - {@link SQLiteQueryBuilder#setStrict(boolean)} true (blocks injection via
 *    selection and enforces the grammar).
 *  - {@link SQLiteQueryBuilder#setProjectionMap(Map)} whitelists selectable
 *    columns; unknown columns are rejected.
 *  - Explicit projections (never {@code SELECT *}), row-level selection
 *    predicates, and bounded LIMIT/OFFSET pagination on every read.
 */
public class TaskRepository {

    /** Column whitelist enforced by the query builder. */
    private static final Map<String, String> PROJECTION_MAP = buildProjectionMap();

    /** Full projection for list/detail reads (still explicit, no wildcard). */
    private static final String[] FULL_PROJECTION = {
            TaskContract.COL_ID,
            TaskContract.COL_TITLE,
            TaskContract.COL_NOTES,
            TaskContract.COL_DUE_AT,
            TaskContract.COL_REMIND_AT,
            TaskContract.COL_PRIORITY,
            TaskContract.COL_COMPLETED,
            TaskContract.COL_CREATED_AT,
            TaskContract.COL_UPDATED_AT
    };

    /** Minimal projection for alarm re-arming: no sensitive content touched. */
    private static final String[] REMINDER_PROJECTION = {
            TaskContract.COL_ID,
            TaskContract.COL_REMIND_AT
    };

    private final TaskDbHelper helper;

    public TaskRepository(Context context) {
        this.helper = new TaskDbHelper(context);
    }

    private static Map<String, String> buildProjectionMap() {
        HashMap<String, String> m = new HashMap<>();
        for (String col : new String[]{
                TaskContract.COL_ID, TaskContract.COL_TITLE, TaskContract.COL_NOTES,
                TaskContract.COL_DUE_AT, TaskContract.COL_REMIND_AT, TaskContract.COL_PRIORITY,
                TaskContract.COL_COMPLETED, TaskContract.COL_CREATED_AT, TaskContract.COL_UPDATED_AT}) {
            m.put(col, col);
        }
        return m;
    }

    private static SQLiteQueryBuilder newBuilder() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TaskContract.TABLE);
        qb.setStrict(true);
        qb.setProjectionMap(PROJECTION_MAP);
        return qb;
    }

    // ---- Reads -------------------------------------------------------------

    /** Paginated list. Requires an unlocked session (decrypts title/notes). */
    public List<Task> getTasks(boolean includeCompleted, int limit, int offset) {
        SQLiteDatabase db = helper.getReadableDatabase();
        SQLiteQueryBuilder qb = newBuilder();

        String selection = includeCompleted ? null : TaskContract.COL_COMPLETED + " = ?";
        String[] args = includeCompleted ? null : new String[]{"0"};
        String limitClause = Math.max(1, limit) + " OFFSET " + Math.max(0, offset);
        String order = TaskContract.COL_COMPLETED + " ASC, " + TaskContract.COL_DUE_AT + " ASC";

        List<Task> out = new ArrayList<>();
        try (Cursor c = qb.query(db, FULL_PROJECTION, selection, args, null, null, order, limitClause)) {
            while (c.moveToNext()) {
                out.add(mapDecrypted(c));
            }
        }
        return out;
    }

    /** Single row by id (LIMIT 1). Requires an unlocked session. */
    public Task getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        SQLiteQueryBuilder qb = newBuilder();
        try (Cursor c = qb.query(db, FULL_PROJECTION,
                TaskContract.COL_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null, "1")) {
            return c.moveToFirst() ? mapDecrypted(c) : null;
        }
    }

    /**
     * Minimal read used by {@code BootReceiver}: only id + remind_at for future,
     * not-yet-completed reminders. No decryption, bounded result size.
     */
    public List<long[]> getPendingReminderTimes(long now, int limit) {
        SQLiteDatabase db = helper.getReadableDatabase();
        SQLiteQueryBuilder qb = newBuilder();
        String selection = TaskContract.COL_COMPLETED + " = 0 AND "
                + TaskContract.COL_REMIND_AT + " > ?";
        List<long[]> out = new ArrayList<>();
        try (Cursor c = qb.query(db, REMINDER_PROJECTION, selection,
                new String[]{String.valueOf(now)}, null, null,
                TaskContract.COL_REMIND_AT + " ASC", String.valueOf(Math.max(1, limit)))) {
            int idIdx = c.getColumnIndexOrThrow(TaskContract.COL_ID);
            int remIdx = c.getColumnIndexOrThrow(TaskContract.COL_REMIND_AT);
            while (c.moveToNext()) {
                out.add(new long[]{c.getLong(idIdx), c.getLong(remIdx)});
            }
        }
        return out;
    }

    // ---- Writes ------------------------------------------------------------

    public long insert(Task task) {
        SQLiteDatabase db = helper.getWritableDatabase();
        long now = System.currentTimeMillis();
        ContentValues v = toValues(task);
        v.put(TaskContract.COL_CREATED_AT, now);
        v.put(TaskContract.COL_UPDATED_AT, now);
        return db.insertOrThrow(TaskContract.TABLE, null, v);
    }

    public void update(Task task) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = toValues(task);
        v.put(TaskContract.COL_UPDATED_AT, System.currentTimeMillis());
        db.update(TaskContract.TABLE, v,
                TaskContract.COL_ID + " = ?", new String[]{String.valueOf(task.id)});
    }

    public void setCompleted(long id, boolean completed) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(TaskContract.COL_COMPLETED, completed ? 1 : 0);
        v.put(TaskContract.COL_UPDATED_AT, System.currentTimeMillis());
        db.update(TaskContract.TABLE, v,
                TaskContract.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(TaskContract.TABLE,
                TaskContract.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Time-based expiry: purge completed tasks last updated before the cutoff. */
    public int purgeExpiredCompleted(long cutoffMillis) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(TaskContract.TABLE,
                TaskContract.COL_COMPLETED + " = 1 AND " + TaskContract.COL_UPDATED_AT + " < ?",
                new String[]{String.valueOf(cutoffMillis)});
    }

    /** Full wipe for logout / reset. */
    public void wipeAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(TaskContract.TABLE, null, null);
    }

    // ---- Helpers -----------------------------------------------------------

    private ContentValues toValues(Task t) {
        ContentValues v = new ContentValues();
        v.put(TaskContract.COL_TITLE, DataCipher.encrypt(t.title));
        v.put(TaskContract.COL_NOTES, DataCipher.encrypt(t.notes));
        v.put(TaskContract.COL_DUE_AT, t.dueAt);
        v.put(TaskContract.COL_REMIND_AT, t.remindAt);
        v.put(TaskContract.COL_PRIORITY, t.priority);
        v.put(TaskContract.COL_COMPLETED, t.completed ? 1 : 0);
        return v;
    }

    private Task mapDecrypted(Cursor c) {
        Task t = new Task();
        t.id = c.getLong(c.getColumnIndexOrThrow(TaskContract.COL_ID));
        t.title = DataCipher.decrypt(c.getString(c.getColumnIndexOrThrow(TaskContract.COL_TITLE)));
        t.notes = DataCipher.decrypt(c.getString(c.getColumnIndexOrThrow(TaskContract.COL_NOTES)));
        t.dueAt = c.getLong(c.getColumnIndexOrThrow(TaskContract.COL_DUE_AT));
        t.remindAt = c.getLong(c.getColumnIndexOrThrow(TaskContract.COL_REMIND_AT));
        t.priority = c.getInt(c.getColumnIndexOrThrow(TaskContract.COL_PRIORITY));
        t.completed = c.getInt(c.getColumnIndexOrThrow(TaskContract.COL_COMPLETED)) == 1;
        t.createdAt = c.getLong(c.getColumnIndexOrThrow(TaskContract.COL_CREATED_AT));
        t.updatedAt = c.getLong(c.getColumnIndexOrThrow(TaskContract.COL_UPDATED_AT));
        return t;
    }
}

package com.taskmanager.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Local SQLite database for task storage.
 *
 * Compliance measures:
 * - Explicit column projection maps via setProjectionMap() on all query builders.
 * - All user-supplied values are passed as parameterized selection args (no string concatenation).
 * - Row-level predicates limit returned data to active (non-expired) tasks by default.
 * - Time-based cleanup of completed tasks is enforced by the retention policy.
 * - Logging is guarded by BuildConfig.DEBUG; no PII or user data is logged.
 */
public final class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "tasks.db";
    private static final int DATABASE_VERSION = 1;

    // Table name
    static final String TABLE_TASKS = "tasks";

    // Column names — explicitly declared; only necessary columns exist
    static final String COL_ID = "_id";
    static final String COL_TITLE = "title";
    static final String COL_DESCRIPTION = "description";
    static final String COL_DUE_DATE = "due_date";
    static final String COL_PRIORITY = "priority";
    static final String COL_STATUS = "status";
    static final String COL_REMINDER_OFFSET = "reminder_offset";
    static final String COL_CREATED_AT = "created_at";
    static final String COL_COMPLETED_AT = "completed_at";

    // Explicit projection map: maps query column aliases to physical columns.
    // Every query builder uses this to enforce column whitelisting.
    private static final Map<String, String> PROJECTION_MAP = buildProjectionMap();

    // Minimal projection: only the columns needed for list display
    static final String[] LIST_PROJECTION = {
            COL_ID, COL_TITLE, COL_DUE_DATE, COL_PRIORITY,
            COL_STATUS, COL_REMINDER_OFFSET
    };

    // Full projection: all columns, used only when viewing/editing a single task
    static final String[] FULL_PROJECTION = {
            COL_ID, COL_TITLE, COL_DESCRIPTION, COL_DUE_DATE, COL_PRIORITY,
            COL_STATUS, COL_REMINDER_OFFSET, COL_CREATED_AT, COL_COMPLETED_AT
    };

    private static Map<String, String> buildProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(COL_ID, COL_ID);
        map.put(COL_TITLE, COL_TITLE);
        map.put(COL_DESCRIPTION, COL_DESCRIPTION);
        map.put(COL_DUE_DATE, COL_DUE_DATE);
        map.put(COL_PRIORITY, COL_PRIORITY);
        map.put(COL_STATUS, COL_STATUS);
        map.put(COL_REMINDER_OFFSET, COL_REMINDER_OFFSET);
        map.put(COL_CREATED_AT, COL_CREATED_AT);
        map.put(COL_COMPLETED_AT, COL_COMPLETED_AT);
        return Collections.unmodifiableMap(map);
    }

    private static volatile DatabaseHelper instance;

    /**
     * Thread-safe singleton accessor.
     */
    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        // Enable WAL for better concurrent access
        setWriteAheadLoggingEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_TASKS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT NOT NULL DEFAULT '', "
                + COL_DUE_DATE + " INTEGER NOT NULL DEFAULT 0, "
                + COL_PRIORITY + " INTEGER NOT NULL DEFAULT " + Task.PRIORITY_MEDIUM + ", "
                + COL_STATUS + " INTEGER NOT NULL DEFAULT " + Task.STATUS_PENDING + ", "
                + COL_REMINDER_OFFSET + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CREATED_AT + " INTEGER NOT NULL, "
                + COL_COMPLETED_AT + " INTEGER NOT NULL DEFAULT 0"
                + ")");

        // Index on due_date for efficient sorted queries
        db.execSQL("CREATE INDEX idx_tasks_due_date ON " + TABLE_TASKS + "(" + COL_DUE_DATE + ")");
        // Index on status for filtering active/completed tasks
        db.execSQL("CREATE INDEX idx_tasks_status ON " + TABLE_TASKS + "(" + COL_STATUS + ")");
        // Index on priority for priority-based sorting
        db.execSQL("CREATE INDEX idx_tasks_priority ON " + TABLE_TASKS + "(" + COL_PRIORITY + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (BuildConfig.DEBUG_LOG) {
            Log.w(TAG, "Upgrading database from version " + oldVersion + " to " + newVersion);
        }
        // Future migration path: add ALTER TABLE statements per version
    }

    // -------------------------------------------------------------------------
    // CRUD Operations — all use parameterized queries with explicit projections
    // -------------------------------------------------------------------------

    /**
     * Insert a new task. Returns the new row ID, or -1 on failure.
     */
    public long insertTask(Task task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = task.toContentValues();
        long id = db.insertOrThrow(TABLE_TASKS, null, cv);
        if (BuildConfig.DEBUG_LOG && id != -1) {
            Log.d(TAG, "Inserted task with id=" + id);
        }
        return id;
    }

    /**
     * Update an existing task. Returns the number of rows affected.
     */
    public int updateTask(Task task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = task.toContentValues();
        return db.update(
                TABLE_TASKS,
                cv,
                COL_ID + " = ?",
                new String[]{String.valueOf(task.getId())}
        );
    }

    /**
     * Delete a single task by ID.
     */
    public int deleteTask(long taskId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABLE_TASKS,
                COL_ID + " = ?",
                new String[]{String.valueOf(taskId)}
        );
    }

    /**
     * Mark a task as completed with the current timestamp.
     */
    public int completeTask(long taskId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, Task.STATUS_COMPLETED);
        cv.put(COL_COMPLETED_AT, System.currentTimeMillis());
        cv.put(COL_REMINDER_OFFSET, 0); // Cancel reminder on completion
        return db.update(
                TABLE_TASKS,
                cv,
                COL_ID + " = ?",
                new String[]{String.valueOf(taskId)}
        );
    }

    // -------------------------------------------------------------------------
    // Query Methods — explicit projection, parameterized selection
    // -------------------------------------------------------------------------

    /**
     * Retrieve a single task by ID with the full projection.
     */
    public Task getTaskById(long taskId) {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_TASKS);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        try (Cursor cursor = qb.query(
                db,
                FULL_PROJECTION,                   // explicit projection
                COL_ID + " = ?",                   // parameterized selection
                new String[]{String.valueOf(taskId)}, // selection args
                null, null, null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                return Task.fromCursor(cursor);
            }
        }
        return null;
    }

    /**
     * List pending tasks, ordered by due date ascending.
     * Uses minimal projection — only columns needed for list display.
     */
    public List<Task> getPendingTasks(String sortColumn, boolean ascending) {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_TASKS);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        String sortCol = validateSortColumn(sortColumn);
        String orderBy = sortCol + (ascending ? " ASC" : " DESC");

        try (Cursor cursor = qb.query(
                db,
                LIST_PROJECTION,
                COL_STATUS + " = ?",
                new String[]{String.valueOf(Task.STATUS_PENDING)},
                null, null,
                orderBy,
                "200"  // LIMIT to bound result size
        )) {
            List<Task> tasks = new ArrayList<>();
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    tasks.add(Task.fromCursor(cursor));
                }
            }
            return tasks;
        }
    }

    /**
     * List all tasks (pending + completed) for archive view, with a row limit.
     */
    public List<Task> getAllTasks(String sortColumn, boolean ascending) {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_TASKS);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        String sortCol = validateSortColumn(sortColumn);
        String orderBy = sortCol + (ascending ? " ASC" : " DESC");

        try (Cursor cursor = qb.query(
                db,
                LIST_PROJECTION,
                null, null, null, null,
                orderBy,
                "500"  // LIMIT
        )) {
            List<Task> tasks = new ArrayList<>();
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    tasks.add(Task.fromCursor(cursor));
                }
            }
            return tasks;
        }
    }

    /**
     * Query tasks that have an active reminder (reminder_offset > 0, not completed).
     * Used to reschedule alarms after reboot.
     */
    public List<Task> getTasksWithReminders() {
        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE_TASKS);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        try (Cursor cursor = qb.query(
                db,
                new String[]{COL_ID, COL_TITLE, COL_DUE_DATE, COL_REMINDER_OFFSET},
                COL_STATUS + " = ? AND " + COL_REMINDER_OFFSET + " > 0 AND " + COL_DUE_DATE + " > ?",
                new String[]{
                        String.valueOf(Task.STATUS_PENDING),
                        String.valueOf(System.currentTimeMillis())
                },
                null, null, null
        )) {
            List<Task> tasks = new ArrayList<>();
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    tasks.add(Task.fromCursor(cursor));
                }
            }
            return tasks;
        }
    }

    // -------------------------------------------------------------------------
    // Retention / Cleanup — time-based expiry of completed tasks
    // -------------------------------------------------------------------------

    /**
     * Delete completed tasks older than the specified retention period.
     *
     * @param retentionDays Number of days to retain completed tasks (0 = delete all completed)
     * @return Number of rows deleted
     */
    public int cleanupCompletedTasks(int retentionDays) {
        SQLiteDatabase db = getWritableDatabase();
        long cutoffMillis = System.currentTimeMillis() - (retentionDays * 24L * 60L * 60L * 1000L);

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Cleaning up completed tasks older than " + retentionDays + " days");
        }

        return db.delete(
                TABLE_TASKS,
                COL_STATUS + " = ? AND " + COL_COMPLETED_AT + " < ? AND " + COL_COMPLETED_AT + " > 0",
                new String[]{
                        String.valueOf(Task.STATUS_COMPLETED),
                        String.valueOf(cutoffMillis)
                }
        );
    }

    /**
     * Delete all tasks whose due date is more than the specified number of days in the past.
     * Ensures old pending tasks don't accumulate indefinitely.
     */
    public int cleanupExpiredPendingTasks(int retentionDays) {
        SQLiteDatabase db = getWritableDatabase();
        long cutoffMillis = System.currentTimeMillis() - (retentionDays * 24L * 60L * 60L * 1000L);

        return db.delete(
                TABLE_TASKS,
                COL_STATUS + " = ? AND " + COL_DUE_DATE + " < ? AND " + COL_DUE_DATE + " > 0",
                new String[]{
                        String.valueOf(Task.STATUS_PENDING),
                        String.valueOf(cutoffMillis)
                }
        );
    }

    /**
     * Whitelist the sort column to prevent SQL injection via order-by.
     */
    private String validateSortColumn(String column) {
        if (column == null) return COL_DUE_DATE;
        switch (column) {
            case COL_DUE_DATE:
            case COL_PRIORITY:
            case COL_CREATED_AT:
            case COL_TITLE:
                return column;
            default:
                if (BuildConfig.DEBUG_LOG) {
                    Log.w(TAG, "Unknown sort column requested: " + column + ", defaulting to due_date");
                }
                return COL_DUE_DATE;
        }
    }
}

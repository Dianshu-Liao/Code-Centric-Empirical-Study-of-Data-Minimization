package com.example.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.model.Task;
import com.example.util.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite database helper for local task storage.
 * Implements strict projection whitelisting via SQLiteQueryBuilder.setProjectionMap() and setStrict(true).
 * Includes automatic time-based expiry (TTL) purging to comply with Data Minimization policies.
 */
public class TaskDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "TaskDatabaseHelper";
    private static final String DATABASE_NAME = "task_manager.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_TASKS = "tasks";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_DUE_DATE = "due_date";
    public static final String COLUMN_PRIORITY = "priority";
    public static final String COLUMN_IS_COMPLETED = "is_completed";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_EXPIRES_AT = "expires_at";

    // Whitelisted projection map for column whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_TITLE, COLUMN_TITLE);
        PROJECTION_MAP.put(COLUMN_DESCRIPTION, COLUMN_DESCRIPTION);
        PROJECTION_MAP.put(COLUMN_DUE_DATE, COLUMN_DUE_DATE);
        PROJECTION_MAP.put(COLUMN_PRIORITY, COLUMN_PRIORITY);
        PROJECTION_MAP.put(COLUMN_IS_COMPLETED, COLUMN_IS_COMPLETED);
        PROJECTION_MAP.put(COLUMN_CREATED_AT, COLUMN_CREATED_AT);
        PROJECTION_MAP.put(COLUMN_EXPIRES_AT, COLUMN_EXPIRES_AT);
    }

    // Default whitelisted projection array (avoid SELECT *)
    public static final String[] DEFAULT_PROJECTION = new String[] {
            COLUMN_ID,
            COLUMN_TITLE,
            COLUMN_DESCRIPTION,
            COLUMN_DUE_DATE,
            COLUMN_PRIORITY,
            COLUMN_IS_COMPLETED,
            COLUMN_CREATED_AT,
            COLUMN_EXPIRES_AT
    };

    public TaskDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TASKS_TABLE = "CREATE TABLE " + TABLE_TASKS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TITLE + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT, "
                + COLUMN_DUE_DATE + " INTEGER, "
                + COLUMN_PRIORITY + " INTEGER DEFAULT 2, "
                + COLUMN_IS_COMPLETED + " INTEGER DEFAULT 0, "
                + COLUMN_CREATED_AT + " INTEGER NOT NULL, "
                + COLUMN_EXPIRES_AT + " INTEGER DEFAULT 0"
                + ");";
        db.execSQL(CREATE_TASKS_TABLE);
        Logger.d(TAG, "Tasks table created with strict constraints.");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
    }

    /**
     * Executes strict query with column whitelisting via SQLiteQueryBuilder.
     */
    public Cursor queryTasksStrict(String selection, String[] selectionArgs, String sortOrder, String limit) {
        SQLiteDatabase db = this.getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_TASKS);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true); // Enforce column whitelisting and prevent SQL injection

        return builder.query(db, DEFAULT_PROJECTION, selection, selectionArgs, null, null, sortOrder, limit);
    }

    /**
     * Inserts a task into the database.
     */
    public long insertTask(Task task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_DESCRIPTION, task.getDescription());
        values.put(COLUMN_DUE_DATE, task.getDueDate());
        values.put(COLUMN_PRIORITY, task.getPriority());
        values.put(COLUMN_IS_COMPLETED, task.isCompleted() ? 1 : 0);
        values.put(COLUMN_CREATED_AT, task.getCreatedAt());
        values.put(COLUMN_EXPIRES_AT, task.getExpiresAt());

        long id = db.insert(TABLE_TASKS, null, values);
        Logger.d(TAG, "Task inserted.");
        return id;
    }

    /**
     * Updates an existing task by ID.
     */
    public int updateTask(Task task) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_DESCRIPTION, task.getDescription());
        values.put(COLUMN_DUE_DATE, task.getDueDate());
        values.put(COLUMN_PRIORITY, task.getPriority());
        values.put(COLUMN_IS_COMPLETED, task.isCompleted() ? 1 : 0);
        values.put(COLUMN_EXPIRES_AT, task.getExpiresAt());

        return db.update(TABLE_TASKS, values, COLUMN_ID + " = ?", new String[]{String.valueOf(task.getId())});
    }

    /**
     * Deletes a task by ID.
     */
    public int deleteTask(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_TASKS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Data Minimization: Systematic Purge of Expired Tasks (TTL Policy).
     * Deletes completed tasks older than retention threshold.
     */
    public int purgeExpiredTasks(long currentTimestamp) {
        SQLiteDatabase db = this.getWritableDatabase();
        String whereClause = COLUMN_EXPIRES_AT + " > 0 AND " + COLUMN_EXPIRES_AT + " <= ?";
        String[] whereArgs = new String[]{String.valueOf(currentTimestamp)};
        int deletedCount = db.delete(TABLE_TASKS, whereClause, whereArgs);
        if (deletedCount > 0) {
            Logger.d(TAG, "TTL Policy: Purged " + deletedCount + " expired/old tasks.");
        }
        return deletedCount;
    }

    /**
     * Clears all database records for user data wipe request.
     */
    public void clearAllTasks() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_TASKS, null, null);
        Logger.d(TAG, "All tasks cleared from local database.");
    }
}

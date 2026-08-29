package com.example.taskmanager.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.taskmanager.db.TaskContract.TaskEntry;

/**
 * Manages creation and versioning of the local SQLite database.
 */
public class TaskDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "task_manager.db";
    public static final int DATABASE_VERSION = 1;

    private static final String SQL_CREATE_TASKS =
            "CREATE TABLE " + TaskEntry.TABLE_NAME + " (" +
                    TaskEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    TaskEntry.COLUMN_TITLE + " TEXT NOT NULL, " +
                    TaskEntry.COLUMN_DESCRIPTION + " TEXT, " +
                    TaskEntry.COLUMN_PRIORITY + " INTEGER NOT NULL DEFAULT 1, " +
                    TaskEntry.COLUMN_DUE_DATE + " INTEGER NOT NULL DEFAULT 0, " +
                    TaskEntry.COLUMN_REMINDER_TIME + " INTEGER NOT NULL DEFAULT 0, " +
                    TaskEntry.COLUMN_COMPLETED + " INTEGER NOT NULL DEFAULT 0, " +
                    TaskEntry.COLUMN_CREATED_AT + " INTEGER NOT NULL DEFAULT 0)";

    private static final String SQL_DELETE_TASKS =
            "DROP TABLE IF EXISTS " + TaskEntry.TABLE_NAME;

    public TaskDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TASKS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Simple upgrade strategy for this lightweight app.
        db.execSQL(SQL_DELETE_TASKS);
        onCreate(db);
    }
}

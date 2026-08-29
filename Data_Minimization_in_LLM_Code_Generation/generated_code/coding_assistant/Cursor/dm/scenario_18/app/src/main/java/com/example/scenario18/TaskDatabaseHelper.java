package com.example.scenario18;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class TaskDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "task_manager.db";
    private static final int DATABASE_VERSION = 1;

    public TaskDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TaskContract.TaskEntry.TABLE_NAME + " ("
                + TaskContract.TaskEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + TaskContract.TaskEntry.COLUMN_TITLE + " TEXT NOT NULL, "
                + TaskContract.TaskEntry.COLUMN_NOTE + " TEXT, "
                + TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.TaskEntry.COLUMN_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.TaskEntry.COLUMN_CREATED_AT_MILLIS + " INTEGER NOT NULL, "
                + TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS + " INTEGER NOT NULL, "
                + TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS + " INTEGER NOT NULL DEFAULT 0"
                + ");");
        db.execSQL("CREATE INDEX idx_tasks_updated_at ON " + TaskContract.TaskEntry.TABLE_NAME
                + "(" + TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS + ");");
        db.execSQL("CREATE INDEX idx_tasks_completed_at ON " + TaskContract.TaskEntry.TABLE_NAME
                + "(" + TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TaskContract.TaskEntry.TABLE_NAME);
        onCreate(db);
    }
}

package com.example.taskmanager;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class TaskDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "tasks.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_TASKS = "tasks";
    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";
    public static final String COL_NOTES = "notes";
    public static final String COL_DUE_AT = "due_at";
    public static final String COL_REMIND_AT = "remind_at";
    public static final String COL_COMPLETED = "completed";

    public TaskDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_TASKS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_NOTES + " TEXT, "
                + COL_DUE_AT + " INTEGER NOT NULL, "
                + COL_REMIND_AT + " INTEGER NOT NULL, "
                + COL_COMPLETED + " INTEGER NOT NULL DEFAULT 0"
                + ")";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db);
    }
}

package com.example.taskmanager.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Creates and versions the local SQLite schema. */
public class TaskDbHelper extends SQLiteOpenHelper {

    public TaskDbHelper(Context context) {
        super(context.getApplicationContext(),
                TaskContract.DATABASE_NAME, null, TaskContract.DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TaskContract.TABLE + " ("
                + TaskContract.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + TaskContract.COL_TITLE + " TEXT NOT NULL, "
                + TaskContract.COL_NOTES + " TEXT, "
                + TaskContract.COL_DUE_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.COL_REMIND_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.COL_PRIORITY + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.COL_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.COL_CREATED_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskContract.COL_UPDATED_AT + " INTEGER NOT NULL DEFAULT 0)");

        // Index the columns actually used in selection/sort predicates.
        db.execSQL("CREATE INDEX idx_tasks_completed_due ON " + TaskContract.TABLE
                + " (" + TaskContract.COL_COMPLETED + ", " + TaskContract.COL_DUE_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TaskContract.TABLE);
        onCreate(db);
    }
}

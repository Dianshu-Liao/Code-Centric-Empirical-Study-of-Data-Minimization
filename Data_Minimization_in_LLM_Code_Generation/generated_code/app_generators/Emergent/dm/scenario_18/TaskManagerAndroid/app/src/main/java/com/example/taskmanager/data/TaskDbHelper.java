package com.example.taskmanager.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.taskmanager.data.TaskContract.TaskEntry;

/**
 * SQLite open helper. The table stores task notes only as encrypted ciphertext
 * (COL_NOTES) — no plaintext sensitive content is persisted.
 */
public class TaskDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "tasks.db";
    private static final int DB_VERSION = 1;

    public TaskDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TaskEntry.TABLE + " ("
                + TaskEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + TaskEntry.COL_TITLE + " TEXT NOT NULL, "
                + TaskEntry.COL_NOTES + " TEXT, "
                + TaskEntry.COL_DUE_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskEntry.COL_REMINDER_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskEntry.COL_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + TaskEntry.COL_CREATED_AT + " INTEGER NOT NULL DEFAULT 0, "
                + TaskEntry.COL_EXPIRES_AT + " INTEGER NOT NULL DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TaskEntry.TABLE);
        onCreate(db);
    }
}

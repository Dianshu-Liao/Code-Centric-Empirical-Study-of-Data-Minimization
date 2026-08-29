package com.example.taskmanager.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

public class AppDatabase extends SQLiteOpenHelper {

    public static final String DB_NAME = "taskmanager.db";
    public static final int DB_VERSION = 1;

    public AppDatabase(@NonNull Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Data minimization: only required columns; no user identifiers; no device identifiers.
        db.execSQL(
                "CREATE TABLE tasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "title TEXT NOT NULL," +
                        "notes TEXT," +
                        "completed INTEGER NOT NULL DEFAULT 0," +
                        "created_at INTEGER NOT NULL," +
                        "reminder_at INTEGER NOT NULL DEFAULT 0" +
                        ")"
        );

        db.execSQL("CREATE INDEX idx_tasks_completed_created ON tasks(completed, created_at)");
        db.execSQL("CREATE INDEX idx_tasks_reminder ON tasks(reminder_at)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Lightweight app: destructive migration for v1.
        db.execSQL("DROP TABLE IF EXISTS tasks");
        onCreate(db);
    }
}

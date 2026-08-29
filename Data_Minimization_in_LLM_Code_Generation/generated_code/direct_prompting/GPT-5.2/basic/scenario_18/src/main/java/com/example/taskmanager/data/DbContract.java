package com.example.taskmanager.data;

import android.provider.BaseColumns;

public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "task_manager.db";
    public static final int DB_VERSION = 1;

    public static final class Tasks implements BaseColumns {
        public static final String TABLE = "tasks";
        public static final String COL_TITLE = "title";
        public static final String COL_NOTES = "notes";
        public static final String COL_DUE_AT = "due_at";
        public static final String COL_REMIND_AT = "remind_at";
        public static final String COL_COMPLETED = "completed";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_UPDATED_AT = "updated_at";
    }
}

package com.example.taskmanager.db;

import android.provider.BaseColumns;

/**
 * Contract describing the SQLite schema for tasks.
 */
public final class TaskContract {

    private TaskContract() {
    }

    public static class TaskEntry implements BaseColumns {
        public static final String TABLE_NAME = "tasks";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_DESCRIPTION = "description";
        public static final String COLUMN_PRIORITY = "priority";
        public static final String COLUMN_DUE_DATE = "due_date";
        public static final String COLUMN_REMINDER_TIME = "reminder_time";
        public static final String COLUMN_COMPLETED = "completed";
        public static final String COLUMN_CREATED_AT = "created_at";
    }
}

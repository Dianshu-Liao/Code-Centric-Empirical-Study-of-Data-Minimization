package com.example.scenario18;

import android.net.Uri;
import android.provider.BaseColumns;

public final class TaskContract {
    private TaskContract() {}

    public static final String AUTHORITY = "com.example.scenario18.provider";
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + AUTHORITY);
    public static final String PATH_TASKS = "tasks";

    public static final class TaskEntry implements BaseColumns {
        public static final String TABLE_NAME = "tasks";
        public static final Uri CONTENT_URI = BASE_CONTENT_URI.buildUpon().appendPath(PATH_TASKS).build();

        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_NOTE = "note";
        public static final String COLUMN_DUE_AT_MILLIS = "due_at_millis";
        public static final String COLUMN_REMINDER_AT_MILLIS = "reminder_at_millis";
        public static final String COLUMN_IS_COMPLETED = "is_completed";
        public static final String COLUMN_CREATED_AT_MILLIS = "created_at_millis";
        public static final String COLUMN_UPDATED_AT_MILLIS = "updated_at_millis";
        public static final String COLUMN_COMPLETED_AT_MILLIS = "completed_at_millis";
    }
}

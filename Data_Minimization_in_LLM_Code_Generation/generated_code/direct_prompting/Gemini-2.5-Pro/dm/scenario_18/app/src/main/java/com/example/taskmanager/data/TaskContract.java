package com.example.taskmanager.data;

import android.net.Uri;
import android.provider.BaseColumns;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class TaskContract {

    private TaskContract() {}

    public static final String CONTENT_AUTHORITY = "com.example.taskmanager.provider";
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + CONTENT_AUTHORITY);
    public static final String PATH_TASKS = "tasks";

    public static final class TaskEntry implements BaseColumns {
        public static final Uri CONTENT_URI = Uri.withAppendedPath(BASE_CONTENT_URI, PATH_TASKS);

        public static final String TABLE_NAME = "tasks";

        public static final String _ID = BaseColumns._ID;
        public static final String COLUMN_NAME_TITLE = "title";
        public static final String COLUMN_NAME_DESCRIPTION = "description";
        public static final String COLUMN_NAME_DUE_DATE = "due_date";
        public static final String COLUMN_NAME_COMPLETED = "completed";

        /**
         * Guideline Compliance: Define minimal default projections.
         * This projection is used when a query doesn't specify columns,
         * ensuring only necessary data is returned.
         */
        public static final String[] DEFAULT_PROJECTION = new String[]{
                _ID,
                COLUMN_NAME_TITLE,
                COLUMN_NAME_DUE_DATE,
                COLUMN_NAME_COMPLETED
        };

        /**
         * Guideline Compliance: Enforce column whitelisting.
         * This set contains all valid columns and is used by the ContentProvider
         * to validate incoming projection arrays.
         */
        public static final Set<String> ALL_COLUMNS_SET = new HashSet<>(Arrays.asList(
                _ID,
                COLUMN_NAME_TITLE,
                COLUMN_NAME_DESCRIPTION,
                COLUMN_NAME_DUE_DATE,
                COLUMN_NAME_COMPLETED
        ));
    }
}

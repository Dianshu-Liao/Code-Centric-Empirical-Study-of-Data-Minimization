package com.example.taskmanager.data;

import android.provider.BaseColumns;

import java.util.HashMap;
import java.util.Map;

/**
 * Schema definition plus the column whitelist enforced through
 * {@link android.database.sqlite.SQLiteQueryBuilder#setProjectionMap(Map)}.
 * Only columns present in this map may be queried; combined with setStrict(true)
 * this blocks column injection and over-fetching.
 */
public final class TaskContract {

    private TaskContract() { }

    public static final class TaskEntry implements BaseColumns {
        public static final String TABLE = "tasks";
        public static final String COL_TITLE = "title";
        public static final String COL_NOTES = "notes_enc";     // AES-GCM ciphertext
        public static final String COL_DUE_AT = "due_at";
        public static final String COL_REMINDER_AT = "reminder_at";
        public static final String COL_COMPLETED = "completed";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }

    /** Column whitelist for SQLiteQueryBuilder.setProjectionMap(). */
    public static Map<String, String> projectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(TaskEntry._ID, TaskEntry._ID);
        map.put(TaskEntry.COL_TITLE, TaskEntry.COL_TITLE);
        map.put(TaskEntry.COL_NOTES, TaskEntry.COL_NOTES);
        map.put(TaskEntry.COL_DUE_AT, TaskEntry.COL_DUE_AT);
        map.put(TaskEntry.COL_REMINDER_AT, TaskEntry.COL_REMINDER_AT);
        map.put(TaskEntry.COL_COMPLETED, TaskEntry.COL_COMPLETED);
        map.put(TaskEntry.COL_CREATED_AT, TaskEntry.COL_CREATED_AT);
        map.put(TaskEntry.COL_EXPIRES_AT, TaskEntry.COL_EXPIRES_AT);
        return map;
    }
}

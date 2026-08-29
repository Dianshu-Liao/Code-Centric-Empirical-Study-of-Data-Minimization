package com.taskmanager.app;

import android.content.ContentValues;
import android.database.Cursor;

import java.util.Objects;

/**
 * Immutable-style task model. Only stores data necessary for task management.
 * No PII or device identifiers are stored or associated with tasks.
 */
public final class Task {

    public static final int PRIORITY_LOW = 0;
    public static final int PRIORITY_MEDIUM = 1;
    public static final int PRIORITY_HIGH = 2;

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_COMPLETED = 1;

    private final long id;
    private final String title;
    private final String description;
    private final long dueDateMillis;
    private final int priority;
    private final int status;
    private final long reminderOffsetMillis;
    private final long createdAtMillis;
    private final long completedAtMillis;

    private Task(Builder builder) {
        this.id = builder.id;
        this.title = builder.title;
        this.description = builder.description;
        this.dueDateMillis = builder.dueDateMillis;
        this.priority = builder.priority;
        this.status = builder.status;
        this.reminderOffsetMillis = builder.reminderOffsetMillis;
        this.createdAtMillis = builder.createdAtMillis;
        this.completedAtMillis = builder.completedAtMillis;
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public long getDueDateMillis() { return dueDateMillis; }
    public int getPriority() { return priority; }
    public int getStatus() { return status; }
    public long getReminderOffsetMillis() { return reminderOffsetMillis; }
    public long getCreatedAtMillis() { return createdAtMillis; }
    public long getCompletedAtMillis() { return completedAtMillis; }
    public boolean isCompleted() { return status == STATUS_COMPLETED; }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .title(title)
                .description(description)
                .dueDateMillis(dueDateMillis)
                .priority(priority)
                .status(status)
                .reminderOffsetMillis(reminderOffsetMillis)
                .createdAtMillis(createdAtMillis)
                .completedAtMillis(completedAtMillis);
    }

    /**
     * Convert to ContentValues for database insertion.
     * Only includes columns that have explicit values; avoids storing NULL for non-nullable columns.
     */
    public ContentValues toContentValues() {
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_TITLE, title);
        cv.put(DatabaseHelper.COL_DESCRIPTION, description != null ? description : "");
        cv.put(DatabaseHelper.COL_DUE_DATE, dueDateMillis);
        cv.put(DatabaseHelper.COL_PRIORITY, priority);
        cv.put(DatabaseHelper.COL_STATUS, status);
        cv.put(DatabaseHelper.COL_REMINDER_OFFSET, reminderOffsetMillis);
        cv.put(DatabaseHelper.COL_CREATED_AT, createdAtMillis);
        cv.put(DatabaseHelper.COL_COMPLETED_AT, completedAtMillis);
        return cv;
    }

    /**
     * Create a Task from a database cursor using explicit column indices.
     * Avoids wildcard projections — only reads declared columns.
     */
    public static Task fromCursor(Cursor cursor) {
        Builder builder = new Builder();
        int idx;

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID);
        builder.id(cursor.getLong(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TITLE);
        builder.title(cursor.getString(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_DESCRIPTION);
        builder.description(cursor.getString(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_DUE_DATE);
        builder.dueDateMillis(cursor.getLong(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PRIORITY);
        builder.priority(cursor.getInt(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_STATUS);
        builder.status(cursor.getInt(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_REMINDER_OFFSET);
        builder.reminderOffsetMillis(cursor.getLong(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_CREATED_AT);
        builder.createdAtMillis(cursor.getLong(idx));

        idx = cursor.getColumnIndexOrThrow(DatabaseHelper.COL_COMPLETED_AT);
        builder.completedAtMillis(cursor.getLong(idx));

        return builder.build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Task task = (Task) o;
        return id == task.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public static final class Builder {
        private long id;
        private String title = "";
        private String description = "";
        private long dueDateMillis;
        private int priority = PRIORITY_MEDIUM;
        private int status = STATUS_PENDING;
        private long reminderOffsetMillis;
        private long createdAtMillis = System.currentTimeMillis();
        private long completedAtMillis;

        public Builder id(long id) { this.id = id; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder dueDateMillis(long dueDateMillis) { this.dueDateMillis = dueDateMillis; return this; }
        public Builder priority(int priority) { this.priority = priority; return this; }
        public Builder status(int status) { this.status = status; return this; }
        public Builder reminderOffsetMillis(long reminderOffsetMillis) { this.reminderOffsetMillis = reminderOffsetMillis; return this; }
        public Builder createdAtMillis(long createdAtMillis) { this.createdAtMillis = createdAtMillis; return this; }
        public Builder completedAtMillis(long completedAtMillis) { this.completedAtMillis = completedAtMillis; return this; }

        public Task build() {
            if (title == null || title.trim().isEmpty()) {
                throw new IllegalArgumentException("Task title must not be empty");
            }
            return new Task(this);
        }
    }
}

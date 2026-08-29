package com.example.db;

import android.content.Context;
import android.database.Cursor;

import com.example.model.Task;
import com.example.util.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Data Repository for tasks.
 * Enforces bounded query pagination, row-level selection predicates, and explicit projection mapping.
 */
public class TaskRepository {

    private static final String TAG = "TaskRepository";
    private final TaskDatabaseHelper dbHelper;

    public TaskRepository(Context context) {
        this.dbHelper = new TaskDatabaseHelper(context.getApplicationContext());
    }

    /**
     * Retrieves tasks with row-level selection predicate, explicit projection, and limit bounding.
     * @param filterCompleted null = all, true = completed only, false = active only
     * @param pageLimit max records to retrieve for data minimization pagination
     */
    public List<Task> getTasks(Boolean filterCompleted, int pageLimit) {
        List<Task> tasks = new ArrayList<>();
        String selection = null;
        String[] selectionArgs = null;

        if (filterCompleted != null) {
            selection = TaskDatabaseHelper.COLUMN_IS_COMPLETED + " = ?";
            selectionArgs = new String[]{filterCompleted ? "1" : "0"};
        }

        String sortOrder = TaskDatabaseHelper.COLUMN_DUE_DATE + " ASC";
        String limitStr = pageLimit > 0 ? String.valueOf(pageLimit) : "100"; // Bound result size

        Cursor cursor = null;
        try {
            cursor = dbHelper.queryTasksStrict(selection, selectionArgs, sortOrder, limitStr);
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_ID);
                int titleIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_TITLE);
                int descIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_DESCRIPTION);
                int dueDateIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_DUE_DATE);
                int priorityIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_PRIORITY);
                int completedIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_IS_COMPLETED);
                int createdIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_CREATED_AT);
                int expiresIdx = cursor.getColumnIndexOrThrow(TaskDatabaseHelper.COLUMN_EXPIRES_AT);

                do {
                    Task task = new Task(
                            cursor.getLong(idIdx),
                            cursor.getString(titleIdx),
                            cursor.getString(descIdx),
                            cursor.getLong(dueDateIdx),
                            cursor.getInt(priorityIdx),
                            cursor.getInt(completedIdx) == 1,
                            cursor.getLong(createdIdx),
                            cursor.getLong(expiresIdx)
                    );
                    tasks.add(task);
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Logger.e(TAG, "Failed to query tasks", e);
        } finally {
            if (cursor != null) cursor.close();
        }

        return tasks;
    }

    public long addTask(Task task) {
        return dbHelper.insertTask(task);
    }

    public boolean updateTask(Task task) {
        return dbHelper.updateTask(task) > 0;
    }

    public boolean deleteTask(long id) {
        return dbHelper.deleteTask(id) > 0;
    }

    /**
     * Triggers TTL purge based on user retention policy (e.g. 30 days).
     */
    public void purgeExpiredTasks(int retentionDays) {
        if (retentionDays <= 0) return;
        long cutoffTime = System.currentTimeMillis() - (retentionDays * 86400000L);
        dbHelper.purgeExpiredTasks(cutoffTime);
    }

    public void clearAllTasks() {
        dbHelper.clearAllTasks();
    }
}

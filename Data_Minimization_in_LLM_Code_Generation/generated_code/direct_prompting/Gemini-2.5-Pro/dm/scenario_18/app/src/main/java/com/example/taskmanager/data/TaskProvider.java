package com.example.taskmanager.data;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.taskmanager.BuildConfig;

public class TaskProvider extends ContentProvider {

    private static final String TAG = "TaskProvider";
    private TaskDbHelper mDbHelper;

    private static final int TASKS = 100;
    private static final int TASK_ID = 101;

    private static final UriMatcher sUriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        sUriMatcher.addURI(TaskContract.CONTENT_AUTHORITY, TaskContract.PATH_TASKS, TASKS);
        sUriMatcher.addURI(TaskContract.CONTENT_AUTHORITY, TaskContract.PATH_TASKS + "/#", TASK_ID);
    }

    @Override
    public boolean onCreate() {
        mDbHelper = new TaskDbHelper(getContext());
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection, @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        SQLiteDatabase database = mDbHelper.getReadableDatabase();
        Cursor cursor;

        // Guideline Compliance: For app-local databases, explicitly specify required columns.
        // Here we validate the projection and use a default if none is provided.
        String[] finalProjection;
        if (projection == null) {
            // Guideline: Define minimal default projections.
            finalProjection = TaskContract.TaskEntry.DEFAULT_PROJECTION;
        } else {
            // Guideline: Enforce column whitelisting.
            for (String col : projection) {
                if (!TaskContract.TaskEntry.ALL_COLUMNS_SET.contains(col)) {
                    throw new IllegalArgumentException("Unknown column in projection: " + col);
                }
            }
            finalProjection = projection;
        }

        int match = sUriMatcher.match(uri);
        switch (match) {
            case TASKS:
                cursor = database.query(TaskContract.TaskEntry.TABLE_NAME, finalProjection, selection, selectionArgs, null, null, sortOrder);
                break;
            case TASK_ID:
                // Guideline: Apply row-level predicates.
                selection = TaskContract.TaskEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                cursor = database.query(TaskContract.TaskEntry.TABLE_NAME, finalProjection, selection, selectionArgs, null, null, sortOrder);
                break;
            default:
                throw new IllegalArgumentException("Cannot query unknown URI " + uri);
        }

        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        final int match = sUriMatcher.match(uri);
        if (match == TASKS) {
            return insertTask(uri, values);
        }
        throw new IllegalArgumentException("Insertion is not supported for " + uri);
    }

    private Uri insertTask(Uri uri, ContentValues values) {
        // Data validation
        String title = values.getAsString(TaskContract.TaskEntry.COLUMN_NAME_TITLE);
        if (title == null || title.isEmpty()) {
            throw new IllegalArgumentException("Task requires a title");
        }

        SQLiteDatabase database = mDbHelper.getWritableDatabase();
        long id = database.insert(TaskContract.TaskEntry.TABLE_NAME, null, values);

        if (id == -1) {
            // Guideline: Guard log statements to suppress sensitive output in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to insert row for " + uri);
            }
            return null;
        }

        getContext().getContentResolver().notifyChange(uri, null);
        return ContentUris.withAppendedId(uri, id);
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection, @Nullable String[] selectionArgs) {
        final int match = sUriMatcher.match(uri);
        switch (match) {
            case TASKS:
                return updateTask(uri, values, selection, selectionArgs);
            case TASK_ID:
                selection = TaskContract.TaskEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                return updateTask(uri, values, selection, selectionArgs);
            default:
                throw new IllegalArgumentException("Update is not supported for " + uri);
        }
    }

    private int updateTask(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        if (values.size() == 0) {
            return 0;
        }

        // Data validation
        if (values.containsKey(TaskContract.TaskEntry.COLUMN_NAME_TITLE)) {
            String title = values.getAsString(TaskContract.TaskEntry.COLUMN_NAME_TITLE);
            if (title == null || title.isEmpty()) {
                throw new IllegalArgumentException("Task requires a title");
            }
        }

        SQLiteDatabase database = mDbHelper.getWritableDatabase();
        int rowsUpdated = database.update(TaskContract.TaskEntry.TABLE_NAME, values, selection, selectionArgs);

        if (rowsUpdated != 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rowsUpdated;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        SQLiteDatabase database = mDbHelper.getWritableDatabase();
        int rowsDeleted;

        final int match = sUriMatcher.match(uri);
        switch (match) {
            case TASKS:
                rowsDeleted = database.delete(TaskContract.TaskEntry.TABLE_NAME, selection, selectionArgs);
                break;
            case TASK_ID:
                selection = TaskContract.TaskEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                rowsDeleted = database.delete(TaskContract.TaskEntry.TABLE_NAME, selection, selectionArgs);
                break;
            default:
                throw new IllegalArgumentException("Deletion is not supported for " + uri);
        }

        if (rowsDeleted != 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rowsDeleted;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        // Not implemented for this simple app
        return null;
    }
}

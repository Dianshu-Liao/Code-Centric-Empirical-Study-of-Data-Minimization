package com.example.scenario18;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.text.TextUtils;

import java.util.HashMap;
import java.util.Map;

public class TaskProvider extends ContentProvider {
    private static final int TASKS = 100;
    private static final int TASK_ID = 101;

    private static final UriMatcher URI_MATCHER = buildMatcher();
    private static final Map<String, String> TASK_PROJECTION_MAP = buildProjectionMap();
    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 200;
    private static final String QUERY_PARAM_LIMIT = "limit";

    private TaskDatabaseHelper dbHelper;

    private static UriMatcher buildMatcher() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(TaskContract.AUTHORITY, TaskContract.PATH_TASKS, TASKS);
        matcher.addURI(TaskContract.AUTHORITY, TaskContract.PATH_TASKS + "/#", TASK_ID);
        return matcher;
    }

    private static Map<String, String> buildProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(TaskContract.TaskEntry._ID, TaskContract.TaskEntry._ID);
        map.put(TaskContract.TaskEntry.COLUMN_TITLE, TaskContract.TaskEntry.COLUMN_TITLE);
        map.put(TaskContract.TaskEntry.COLUMN_NOTE, TaskContract.TaskEntry.COLUMN_NOTE);
        map.put(TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS, TaskContract.TaskEntry.COLUMN_DUE_AT_MILLIS);
        map.put(TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS, TaskContract.TaskEntry.COLUMN_REMINDER_AT_MILLIS);
        map.put(TaskContract.TaskEntry.COLUMN_IS_COMPLETED, TaskContract.TaskEntry.COLUMN_IS_COMPLETED);
        map.put(TaskContract.TaskEntry.COLUMN_CREATED_AT_MILLIS, TaskContract.TaskEntry.COLUMN_CREATED_AT_MILLIS);
        map.put(TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS, TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS);
        map.put(TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS, TaskContract.TaskEntry.COLUMN_COMPLETED_AT_MILLIS);
        return map;
    }

    @Override
    public boolean onCreate() {
        dbHelper = new TaskDatabaseHelper(getContext());
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TaskContract.TaskEntry.TABLE_NAME);
        builder.setProjectionMap(TASK_PROJECTION_MAP);
        builder.setStrict(true);

        switch (URI_MATCHER.match(uri)) {
            case TASKS:
                break;
            case TASK_ID:
                builder.appendWhere(TaskContract.TaskEntry._ID + "=" + ContentUris.parseId(uri));
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }

        String finalSortOrder = TextUtils.isEmpty(sortOrder)
                ? TaskContract.TaskEntry.COLUMN_UPDATED_AT_MILLIS + " DESC"
                : sortOrder;
        String limit = buildLimitedValue(uri.getQueryParameter(QUERY_PARAM_LIMIT));

        Cursor cursor = builder.query(db, projection, selection, selectionArgs, null, null, finalSortOrder, limit);
        if (cursor != null && getContext() != null) {
            cursor.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return cursor;
    }

    private String buildLimitedValue(String rawLimit) {
        int parsed = DEFAULT_LIMIT;
        if (!TextUtils.isEmpty(rawLimit)) {
            try {
                parsed = Integer.parseInt(rawLimit);
            } catch (NumberFormatException ignored) {
                parsed = DEFAULT_LIMIT;
            }
        }
        if (parsed < 1) {
            parsed = DEFAULT_LIMIT;
        } else if (parsed > MAX_LIMIT) {
            parsed = MAX_LIMIT;
        }
        return String.valueOf(parsed);
    }

    @Override
    public String getType(Uri uri) {
        switch (URI_MATCHER.match(uri)) {
            case TASKS:
                return "vnd.android.cursor.dir/vnd." + TaskContract.AUTHORITY + "." + TaskContract.PATH_TASKS;
            case TASK_ID:
                return "vnd.android.cursor.item/vnd." + TaskContract.AUTHORITY + "." + TaskContract.PATH_TASKS;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        if (URI_MATCHER.match(uri) != TASKS) {
            throw new IllegalArgumentException("Unsupported URI for insert: " + uri);
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insertOrThrow(TaskContract.TaskEntry.TABLE_NAME, null, values);
        Uri inserted = ContentUris.withAppendedId(TaskContract.TaskEntry.CONTENT_URI, id);
        notifyChange(inserted);
        return inserted;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;
        switch (URI_MATCHER.match(uri)) {
            case TASKS:
                rows = db.delete(TaskContract.TaskEntry.TABLE_NAME, selection, selectionArgs);
                break;
            case TASK_ID:
                String idSelection = TaskContract.TaskEntry._ID + "=?";
                String[] idArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                rows = db.delete(TaskContract.TaskEntry.TABLE_NAME, mergeSelection(idSelection, selection), mergeArgs(idArgs, selectionArgs));
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (rows > 0) {
            notifyChange(uri);
        }
        return rows;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;
        switch (URI_MATCHER.match(uri)) {
            case TASKS:
                rows = db.update(TaskContract.TaskEntry.TABLE_NAME, values, selection, selectionArgs);
                break;
            case TASK_ID:
                String idSelection = TaskContract.TaskEntry._ID + "=?";
                String[] idArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                rows = db.update(TaskContract.TaskEntry.TABLE_NAME, values, mergeSelection(idSelection, selection), mergeArgs(idArgs, selectionArgs));
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (rows > 0) {
            notifyChange(uri);
        }
        return rows;
    }

    private void notifyChange(Uri uri) {
        if (getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
    }

    private String mergeSelection(String left, String right) {
        if (TextUtils.isEmpty(right)) {
            return left;
        }
        return "(" + left + ") AND (" + right + ")";
    }

    private String[] mergeArgs(String[] left, String[] right) {
        if (right == null || right.length == 0) {
            return left;
        }
        String[] merged = new String[left.length + right.length];
        System.arraycopy(left, 0, merged, 0, left.length);
        System.arraycopy(right, 0, merged, left.length, right.length);
        return merged;
    }
}

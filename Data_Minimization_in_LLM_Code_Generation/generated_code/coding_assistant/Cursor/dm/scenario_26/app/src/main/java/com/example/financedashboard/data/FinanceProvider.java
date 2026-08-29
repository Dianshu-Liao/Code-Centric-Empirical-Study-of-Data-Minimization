package com.example.financedashboard.data;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class FinanceProvider extends ContentProvider {

    private static final int ACCOUNTS = 100;
    private static final int ACCOUNT_ID = 101;
    private static final int DEFAULT_LIMIT = 50;

    private static final UriMatcher URI_MATCHER = buildUriMatcher();

    private FinanceDbHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new FinanceDbHelper(requireContextOrThrow());
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri,
                        @Nullable String[] projection,
                        @Nullable String selection,
                        @Nullable String[] selectionArgs,
                        @Nullable String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int match = URI_MATCHER.match(uri);

        if (match != ACCOUNTS && match != ACCOUNT_ID) {
            throw new IllegalArgumentException("Unsupported URI: " + uri);
        }

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(FinanceContract.Accounts.TABLE_NAME);
        builder.setProjectionMap(FinanceContract.Accounts.projectionMap());
        builder.setStrict(true);

        String[] resolvedProjection = projection == null || projection.length == 0
                ? FinanceContract.Accounts.SAFE_DEFAULT_PROJECTION
                : projection;

        String resolvedSelection = selection;
        String[] resolvedSelectionArgs = selectionArgs;
        if (match == ACCOUNT_ID) {
            String id = uri.getLastPathSegment();
            String idSelection = FinanceContract.Accounts._ID + "=?";
            if (TextUtils.isEmpty(selection)) {
                resolvedSelection = idSelection;
                resolvedSelectionArgs = new String[]{id};
            } else {
                resolvedSelection = "(" + selection + ") AND " + idSelection;
                resolvedSelectionArgs = appendArg(selectionArgs, id);
            }
        }

        String limit = uri.getQueryParameter("limit");
        if (TextUtils.isEmpty(limit)) {
            limit = String.valueOf(DEFAULT_LIMIT);
        }

        Cursor cursor = builder.query(
                db,
                resolvedProjection,
                resolvedSelection,
                resolvedSelectionArgs,
                null,
                null,
                TextUtils.isEmpty(sortOrder) ? FinanceContract.Accounts.COLUMN_UPDATED_AT_MS + " DESC" : sortOrder,
                limit
        );

        if (cursor != null) {
            cursor.setNotificationUri(requireContextOrThrow().getContentResolver(), uri);
        }

        return cursor;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        int match = URI_MATCHER.match(uri);
        if (match == ACCOUNTS) {
            return "vnd.android.cursor.dir/vnd.financedashboard.account";
        }
        if (match == ACCOUNT_ID) {
            return "vnd.android.cursor.item/vnd.financedashboard.account";
        }
        throw new IllegalArgumentException("Unsupported URI: " + uri);
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        if (URI_MATCHER.match(uri) != ACCOUNTS) {
            throw new IllegalArgumentException("Unsupported URI for insert: " + uri);
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues sanitized = sanitizeForInsert(values);
        long id = db.insertOrThrow(FinanceContract.Accounts.TABLE_NAME, null, sanitized);
        Uri newUri = ContentUris.withAppendedId(FinanceContract.Accounts.CONTENT_URI, id);
        requireContextOrThrow().getContentResolver().notifyChange(uri, null);
        return newUri;
    }

    @Override
    public int update(@NonNull Uri uri,
                      @Nullable ContentValues values,
                      @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        int match = URI_MATCHER.match(uri);
        if (match != ACCOUNT_ID) {
            throw new IllegalArgumentException("Unsupported URI for update: " + uri);
        }

        String id = uri.getLastPathSegment();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues sanitized = sanitizeForUpdate(values);
        int count = db.update(
                FinanceContract.Accounts.TABLE_NAME,
                sanitized,
                FinanceContract.Accounts._ID + "=?",
                new String[]{id}
        );
        if (count > 0) {
            requireContextOrThrow().getContentResolver().notifyChange(uri, null);
        }
        return count;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        int match = URI_MATCHER.match(uri);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int count;
        if (match == ACCOUNTS) {
            count = db.delete(FinanceContract.Accounts.TABLE_NAME, selection, selectionArgs);
        } else if (match == ACCOUNT_ID) {
            String id = uri.getLastPathSegment();
            count = db.delete(FinanceContract.Accounts.TABLE_NAME, FinanceContract.Accounts._ID + "=?", new String[]{id});
        } else {
            throw new IllegalArgumentException("Unsupported URI for delete: " + uri);
        }
        if (count > 0) {
            requireContextOrThrow().getContentResolver().notifyChange(uri, null);
        }
        return count;
    }

    private Context requireContextOrThrow() {
        Context context = getContext();
        if (context == null) {
            throw new IllegalStateException("ContentProvider context is unavailable");
        }
        return context;
    }

    private static ContentValues sanitizeForInsert(@Nullable ContentValues values) {
        if (values == null) {
            throw new IllegalArgumentException("Values cannot be null");
        }
        ContentValues sanitized = new ContentValues();
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_NAME);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_TYPE);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_BALANCE_CENTS);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_ACCOUNT_NUMBER_ENCRYPTED);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_UPDATED_AT_MS);
        return sanitized;
    }

    private static ContentValues sanitizeForUpdate(@Nullable ContentValues values) {
        if (values == null) {
            throw new IllegalArgumentException("Values cannot be null");
        }
        ContentValues sanitized = new ContentValues();
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_NAME);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_TYPE);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_BALANCE_CENTS);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_ACCOUNT_NUMBER_ENCRYPTED);
        copyIfPresent(values, sanitized, FinanceContract.Accounts.COLUMN_UPDATED_AT_MS);
        return sanitized;
    }

    private static void copyIfPresent(ContentValues src, ContentValues dest, String key) {
        if (src.containsKey(key)) {
            Object value = src.get(key);
            if (value == null) {
                dest.putNull(key);
            } else if (value instanceof String) {
                dest.put(key, (String) value);
            } else if (value instanceof Long) {
                dest.put(key, (Long) value);
            } else if (value instanceof Integer) {
                dest.put(key, (Integer) value);
            } else {
                dest.put(key, value.toString());
            }
        }
    }

    private static String[] appendArg(@Nullable String[] currentArgs, String nextArg) {
        if (currentArgs == null || currentArgs.length == 0) {
            return new String[]{nextArg};
        }
        String[] merged = new String[currentArgs.length + 1];
        System.arraycopy(currentArgs, 0, merged, 0, currentArgs.length);
        merged[currentArgs.length] = nextArg;
        return merged;
    }

    private static UriMatcher buildUriMatcher() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(FinanceContract.AUTHORITY, FinanceContract.Accounts.TABLE_NAME, ACCOUNTS);
        matcher.addURI(FinanceContract.AUTHORITY, FinanceContract.Accounts.TABLE_NAME + "/#", ACCOUNT_ID);
        return matcher;
    }
}

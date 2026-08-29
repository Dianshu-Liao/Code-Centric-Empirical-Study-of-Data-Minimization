package com.example.scenario27.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

public class ProfileProvider extends ContentProvider {
    private static final int PROFILE_COLLECTION = 100;
    private static final int PROFILE_ITEM = 101;
    private static final UriMatcher URI_MATCHER = buildUriMatcher();
    private static final Map<String, String> PROJECTION_MAP = buildProjectionMap();
    private static final String LIMIT_ONE = "1";

    private ProfileDatabaseHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new ProfileDatabaseHelper(getContext());
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(ProfileContract.ProfileEntry.TABLE_NAME);
        queryBuilder.setProjectionMap(PROJECTION_MAP);
        queryBuilder.setStrict(true);

        String finalSelection = selection;
        String[] finalSelectionArgs = selectionArgs;
        String limit = null;

        int match = URI_MATCHER.match(uri);
        if (match == PROFILE_ITEM) {
            String userId = uri.getLastPathSegment();
            finalSelection = ProfileContract.ProfileEntry.COLUMN_USER_ID + " = ?";
            finalSelectionArgs = new String[]{userId};
            limit = LIMIT_ONE;
        } else if (match == PROFILE_COLLECTION) {
            limit = uri.getQueryParameter("limit");
            if (TextUtils.isEmpty(limit)) {
                limit = LIMIT_ONE;
            }
        } else {
            throw new IllegalArgumentException("Unknown URI: " + uri);
        }

        String safeSortOrder = TextUtils.isEmpty(sortOrder)
                ? ProfileContract.ProfileEntry.COLUMN_UPDATED_AT + " DESC"
                : sortOrder;

        Cursor cursor = queryBuilder.query(db, projection, finalSelection, finalSelectionArgs,
                null, null, safeSortOrder, limit);
        if (cursor != null && getContext() != null) {
            cursor.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return cursor;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        int match = URI_MATCHER.match(uri);
        if (match == PROFILE_COLLECTION) {
            return "vnd.android.cursor.dir/vnd.scenario27.profile";
        } else if (match == PROFILE_ITEM) {
            return "vnd.android.cursor.item/vnd.scenario27.profile";
        }
        throw new IllegalArgumentException("Unknown URI: " + uri);
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        if (URI_MATCHER.match(uri) != PROFILE_COLLECTION) {
            throw new IllegalArgumentException("Invalid URI for insert: " + uri);
        }
        validateContentValues(values);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insertWithOnConflict(
                ProfileContract.ProfileEntry.TABLE_NAME,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
        );
        if (id <= 0) {
            throw new IllegalStateException("Insert failed for URI: " + uri);
        }
        Uri insertedUri = Uri.withAppendedPath(ProfileContract.CONTENT_URI, values.getAsString(ProfileContract.ProfileEntry.COLUMN_USER_ID));
        notifyChange(uri);
        return insertedUri;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;
        int match = URI_MATCHER.match(uri);
        if (match == PROFILE_ITEM) {
            rows = db.delete(ProfileContract.ProfileEntry.TABLE_NAME,
                    ProfileContract.ProfileEntry.COLUMN_USER_ID + " = ?",
                    new String[]{uri.getLastPathSegment()});
        } else if (match == PROFILE_COLLECTION) {
            rows = db.delete(ProfileContract.ProfileEntry.TABLE_NAME, selection, selectionArgs);
        } else {
            throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (rows > 0) {
            notifyChange(uri);
        }
        return rows;
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        throw new UnsupportedOperationException("Use insert() with conflict replace.");
    }

    private void notifyChange(@NonNull Uri uri) {
        if (getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
    }

    private static void validateContentValues(@Nullable ContentValues values) {
        if (values == null) {
            throw new IllegalArgumentException("Values must not be null.");
        }
        require(values, ProfileContract.ProfileEntry.COLUMN_USER_ID);
        require(values, ProfileContract.ProfileEntry.COLUMN_NAME);
        require(values, ProfileContract.ProfileEntry.COLUMN_EMAIL);
        require(values, ProfileContract.ProfileEntry.COLUMN_UPDATED_AT);
    }

    private static void require(ContentValues values, String key) {
        if (!values.containsKey(key)) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
    }

    private static UriMatcher buildUriMatcher() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(ProfileContract.AUTHORITY, ProfileContract.ProfileEntry.TABLE_NAME, PROFILE_COLLECTION);
        matcher.addURI(ProfileContract.AUTHORITY, ProfileContract.ProfileEntry.TABLE_NAME + "/*", PROFILE_ITEM);
        return matcher;
    }

    private static Map<String, String> buildProjectionMap() {
        HashMap<String, String> map = new HashMap<>();
        map.put(ProfileContract.ProfileEntry._ID, ProfileContract.ProfileEntry._ID);
        map.put(ProfileContract.ProfileEntry.COLUMN_USER_ID, ProfileContract.ProfileEntry.COLUMN_USER_ID);
        map.put(ProfileContract.ProfileEntry.COLUMN_NAME, ProfileContract.ProfileEntry.COLUMN_NAME);
        map.put(ProfileContract.ProfileEntry.COLUMN_EMAIL, ProfileContract.ProfileEntry.COLUMN_EMAIL);
        map.put(ProfileContract.ProfileEntry.COLUMN_UPDATED_AT, ProfileContract.ProfileEntry.COLUMN_UPDATED_AT);
        return map;
    }
}

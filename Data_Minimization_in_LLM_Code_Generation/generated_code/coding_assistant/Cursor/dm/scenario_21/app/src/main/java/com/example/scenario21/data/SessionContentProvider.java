package com.example.scenario21.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.text.TextUtils;

import com.example.scenario21.BuildConfig;

import java.util.HashMap;
import java.util.Map;

public final class SessionContentProvider extends ContentProvider {
    private static final String AUTHORITY = BuildConfig.APPLICATION_ID + ".provider.sessions";
    private static final String PATH_SESSIONS = "sessions";
    private static final int SESSIONS = 100;
    private static final int SESSION_ID = 101;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        URI_MATCHER.addURI(AUTHORITY, PATH_SESSIONS, SESSIONS);
        URI_MATCHER.addURI(AUTHORITY, PATH_SESSIONS + "/#", SESSION_ID);

        PROJECTION_MAP.put(SessionContract.SessionEntry._ID, SessionContract.SessionEntry._ID);
        PROJECTION_MAP.put(SessionContract.SessionEntry.COLUMN_USERNAME, SessionContract.SessionEntry.COLUMN_USERNAME);
        PROJECTION_MAP.put(SessionContract.SessionEntry.COLUMN_ISSUED_AT, SessionContract.SessionEntry.COLUMN_ISSUED_AT);
        PROJECTION_MAP.put(SessionContract.SessionEntry.COLUMN_EXPIRES_AT, SessionContract.SessionEntry.COLUMN_EXPIRES_AT);
    }

    private SessionDatabaseHelper dbHelper;

    @Override
    public boolean onCreate() {
        if (getContext() == null) {
            return false;
        }
        dbHelper = new SessionDatabaseHelper(getContext());
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        if (dbHelper == null) {
            return null;
        }

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(SessionContract.SessionEntry.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        long now = System.currentTimeMillis();
        String rowFilter = SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " > " + now;
        String finalSelection;

        int match = URI_MATCHER.match(uri);
        if (match == SESSION_ID) {
            String id = uri.getLastPathSegment();
            String idFilter = SessionContract.SessionEntry._ID + "=" + id;
            finalSelection = appendSelection(idFilter, rowFilter);
        } else if (match == SESSIONS) {
            finalSelection = appendSelection(selection, rowFilter);
        } else {
            throw new IllegalArgumentException("Unsupported URI: " + uri);
        }

        String[] effectiveProjection = projection;
        if (effectiveProjection == null || effectiveProjection.length == 0) {
            effectiveProjection = new String[]{
                    SessionContract.SessionEntry._ID,
                    SessionContract.SessionEntry.COLUMN_USERNAME,
                    SessionContract.SessionEntry.COLUMN_EXPIRES_AT
            };
        }

        String effectiveSort = TextUtils.isEmpty(sortOrder)
                ? SessionContract.SessionEntry.COLUMN_EXPIRES_AT + " DESC"
                : sortOrder;

        String limit = uri.getQueryParameter("limit");
        if (TextUtils.isEmpty(limit)) {
            limit = "50";
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = qb.query(db, effectiveProjection, finalSelection, selectionArgs, null, null, effectiveSort, limit);
        if (getContext() != null && c != null) {
            c.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return c;
    }

    @Override
    public String getType(Uri uri) {
        int match = URI_MATCHER.match(uri);
        if (match == SESSIONS) {
            return "vnd.android.cursor.dir/vnd.scenario21.sessions";
        }
        if (match == SESSION_ID) {
            return "vnd.android.cursor.item/vnd.scenario21.sessions";
        }
        throw new IllegalArgumentException("Unsupported URI: " + uri);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Insert is not supported");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Delete is not supported");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Update is not supported");
    }

    private static String appendSelection(String baseSelection, String requiredSelection) {
        if (TextUtils.isEmpty(baseSelection)) {
            return requiredSelection;
        }
        return "(" + baseSelection + ") AND (" + requiredSelection + ")";
    }
}

package com.example.draftsapp;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.util.Log;

import com.example.draftsapp.DraftMessage.Contract;

import java.util.HashMap;
import java.util.Map;

/**
 * ContentProvider for drafts.
 *
 * - {@code setProjectionMap()} whitelists every column so that
 *   callers cannot leak columns that do not exist or were added
 *   by accident.
 * - {@code setStrict(true)} rejects unknown columns in projections
 *   and selection arguments.
 * - The default projection returns only metadata — NOT the body.
 * - Every query enforces a {@code LIMIT} and predicate-based
 *   row-level filtering (expired rows are invisible).
 */
public final class DraftsProvider extends ContentProvider {

    private static final String TAG = "DraftsProvider";

    private static final String AUTHORITY_SUFFIX = ".drafts.provider";

    private static final int DRAFTS       = 1;
    private static final int DRAFT_BY_ID  = 2;

    private static final UriMatcher uriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

    // Column-whitelist projection map — every column explicitly mapped.
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(Contract.COLUMN_ID,         Contract.COLUMN_ID);
        PROJECTION_MAP.put(Contract.COLUMN_RECIPIENT,  Contract.COLUMN_RECIPIENT);
        PROJECTION_MAP.put(Contract.COLUMN_SUBJECT,    Contract.COLUMN_SUBJECT);
        PROJECTION_MAP.put(Contract.COLUMN_BODY,       Contract.COLUMN_BODY);
        PROJECTION_MAP.put(Contract.COLUMN_CREATED_AT, Contract.COLUMN_CREATED_AT);
        PROJECTION_MAP.put(Contract.COLUMN_EXPIRES_AT, Contract.COLUMN_EXPIRES_AT);
    }

    private DraftDbHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new DraftDbHelper(getContext());

        String authority = getContext().getApplicationContext().getPackageName()
            + AUTHORITY_SUFFIX;

        uriMatcher.addURI(authority, "drafts",      DRAFTS);
        uriMatcher.addURI(authority, "drafts/#",    DRAFT_BY_ID);
        return true;
    }

    // ---- query -------------------------------------------------------

    @Override
    public Cursor query(Uri uri,
                        String[] projection,
                        String selection,
                        String[] selectionArgs,
                        String sortOrder) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();

        qb.setTables(Contract.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        // Ensure minimal projection when none is specified.
        if (projection == null || projection.length == 0) {
            projection = Contract.DEFAULT_PROJECTION;
        }

        int match = uriMatcher.match(uri);
        switch (match) {
            case DRAFTS:
                // No additional selection — but expired rows are
                // filtered below.
                break;

            case DRAFT_BY_ID:
                qb.appendWhere(Contract.COLUMN_ID + "="
                    + uri.getLastPathSegment());
                break;

            default:
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Unknown URI: " + uri);
                }
                return null;
        }

        // ---- row-level predicate: hide expired drafts ---------------
        String expirePredicate = Contract.COLUMN_EXPIRES_AT + " >= ?";
        String[] expireArg = {
            String.valueOf(System.currentTimeMillis())
        };

        qb.appendWhere(" AND " + expirePredicate);

        // Merge caller selection with our expiry predicate.
        String[] combinedArgs;
        if (selectionArgs != null) {
            combinedArgs = new String[selectionArgs.length + 1];
            System.arraycopy(selectionArgs, 0, combinedArgs, 0, selectionArgs.length);
            combinedArgs[selectionArgs.length] = expireArg[0];
        } else {
            combinedArgs = expireArg;
        }

        String combinedSelection = (selection != null)
            ? "(" + selection + ") AND " + expirePredicate
            : expirePredicate;

        // Enforce a LIMIT to bound result size.
        String limitedSort = (sortOrder != null)
            ? sortOrder + " LIMIT 200"
            : Contract.COLUMN_CREATED_AT + " DESC LIMIT 200";

        Cursor cursor = qb.query(db, projection, combinedSelection,
            combinedArgs, null, null, limitedSort);

        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    // ---- insert ------------------------------------------------------

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        if (uriMatcher.match(uri) != DRAFTS) {
            return null;
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long rowId = db.insert(Contract.TABLE_NAME, null, values);

        if (rowId == -1) {
            return null;
        }

        Uri resultUri = ContentUris.withAppendedId(uri, rowId);
        getContext().getContentResolver().notifyChange(resultUri, null);
        return resultUri;
    }

    // ---- update ------------------------------------------------------

    @Override
    public int update(Uri uri,
                      ContentValues values,
                      String selection,
                      String[] selectionArgs) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;

        int match = uriMatcher.match(uri);
        switch (match) {
            case DRAFTS:
                rows = db.update(Contract.TABLE_NAME, values,
                    selection, selectionArgs);
                break;
            case DRAFT_BY_ID:
                String idSelection = Contract.COLUMN_ID + "=?";
                String[] idArgs = { uri.getLastPathSegment() };
                rows = db.update(Contract.TABLE_NAME, values,
                    idSelection, idArgs);
                break;
            default:
                return 0;
        }

        if (rows > 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rows;
    }

    // ---- delete ------------------------------------------------------

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;

        int match = uriMatcher.match(uri);
        switch (match) {
            case DRAFTS:
                rows = db.delete(Contract.TABLE_NAME, selection, selectionArgs);
                break;
            case DRAFT_BY_ID:
                rows = db.delete(Contract.TABLE_NAME,
                    Contract.COLUMN_ID + "=?",
                    new String[]{ uri.getLastPathSegment() });
                break;
            default:
                return 0;
        }

        if (rows > 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rows;
    }

    // ---- getType -----------------------------------------------------

    @Override
    public String getType(Uri uri) {
        switch (uriMatcher.match(uri)) {
            case DRAFTS:
                return "vnd.android.cursor.dir/vnd." + AUTHORITY_SUFFIX + ".drafts";
            case DRAFT_BY_ID:
                return "vnd.android.cursor.item/vnd." + AUTHORITY_SUFFIX + ".drafts";
            default:
                return null;
        }
    }
}

package com.example.searchhistorycache;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

final class SearchHistoryStore {

    private final SearchHistoryDbHelper helper;

    SearchHistoryStore(Context context) {
        this.helper = new SearchHistoryDbHelper(context.getApplicationContext());
    }

    void upsertQuery(String query, int limit, long retentionMs) {
        long now = System.currentTimeMillis();
        purgeExpired(retentionMs);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Minimal columns; no full-table reads.
            String[] projection = new String[]{SearchHistoryContract.History._ID};
            String selection = SearchHistoryContract.History.COL_QUERY + " = ?";
            String[] selectionArgs = new String[]{query};

            try (Cursor c = db.query(
                    SearchHistoryContract.History.TABLE,
                    projection,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    null,
                    "1"
            )) {
                ContentValues values = new ContentValues();
                values.put(SearchHistoryContract.History.COL_QUERY, query);
                values.put(SearchHistoryContract.History.COL_LAST_USED_AT, now);

                if (c.moveToFirst()) {
                    db.update(
                            SearchHistoryContract.History.TABLE,
                            values,
                            selection,
                            selectionArgs
                    );
                } else {
                    db.insert(
                            SearchHistoryContract.History.TABLE,
                            null,
                            values
                    );
                }
            }

            // Enforce size bound: delete older rows beyond limit using a subquery with LIMIT.
            // Keep only the most recent `limit` rows.
            String deleteSql =
                    "DELETE FROM " + SearchHistoryContract.History.TABLE +
                            " WHERE " + SearchHistoryContract.History._ID + " NOT IN (" +
                            "   SELECT " + SearchHistoryContract.History._ID +
                            "   FROM " + SearchHistoryContract.History.TABLE +
                            "   ORDER BY " + SearchHistoryContract.History.COL_LAST_USED_AT + " DESC" +
                            "   LIMIT ?" +
                            ")";
            db.execSQL(deleteSql, new Object[]{limit});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    List<String> getRecentQueries(int limit, long retentionMs) {
        purgeExpired(retentionMs);

        SQLiteDatabase db = helper.getReadableDatabase();
        List<String> out = new ArrayList<>();

        // Explicit projection; bounded result size.
        String[] projection = new String[]{
                SearchHistoryContract.History.COL_QUERY
        };

        String orderBy = SearchHistoryContract.History.COL_LAST_USED_AT + " DESC";
        String limitStr = String.valueOf(limit);

        try (Cursor c = db.query(
                SearchHistoryContract.History.TABLE,
                projection,
                null,
                null,
                null,
                null,
                orderBy,
                limitStr
        )) {
            int idxQuery = c.getColumnIndexOrThrow(SearchHistoryContract.History.COL_QUERY);
            while (c.moveToNext()) {
                out.add(c.getString(idxQuery));
            }
        }
        return out;
    }

    void purgeExpired(long retentionMs) {
        long cutoff = System.currentTimeMillis() - retentionMs;
        SQLiteDatabase db = helper.getWritableDatabase();
        String where = SearchHistoryContract.History.COL_LAST_USED_AT + " < ?";
        String[] args = new String[]{String.valueOf(cutoff)};
        db.delete(SearchHistoryContract.History.TABLE, where, args);
    }

    void clearAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(SearchHistoryContract.History.TABLE, null, null);
    }
}

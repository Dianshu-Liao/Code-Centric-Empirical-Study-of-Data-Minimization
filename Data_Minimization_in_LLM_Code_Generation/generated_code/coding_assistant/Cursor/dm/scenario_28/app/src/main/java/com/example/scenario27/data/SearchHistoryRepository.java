package com.example.scenario27.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import androidx.annotation.NonNull;

import com.example.scenario27.model.SearchHistoryItem;
import com.example.scenario27.security.CryptoManager;

import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchHistoryRepository {
    private static final int MAX_CACHE_ITEMS = 30;

    private static final String[] HISTORY_PROJECTION = new String[]{
            SearchHistoryDatabaseHelper.COL_ID,
            SearchHistoryDatabaseHelper.COL_QUERY_IV,
            SearchHistoryDatabaseHelper.COL_QUERY_CIPHER,
            SearchHistoryDatabaseHelper.COL_SEARCHED_AT,
            SearchHistoryDatabaseHelper.COL_EXPIRES_AT
    };

    private final SearchHistoryDatabaseHelper dbHelper;
    private final CryptoManager cryptoManager;

    public SearchHistoryRepository(Context context) {
        this.dbHelper = new SearchHistoryDatabaseHelper(context.getApplicationContext());
        this.cryptoManager = new CryptoManager();
    }

    public void saveSearchQuery(@NonNull String queryText, long retentionHours) throws GeneralSecurityException {
        long now = System.currentTimeMillis();
        long expiry = now + Math.max(1L, retentionHours) * 60L * 60L * 1000L;
        CryptoManager.EncryptedPayload encryptedPayload = cryptoManager.encrypt(queryText);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(SearchHistoryDatabaseHelper.COL_QUERY_IV, encryptedPayload.getIvBase64());
        values.put(SearchHistoryDatabaseHelper.COL_QUERY_CIPHER, encryptedPayload.getCipherTextBase64());
        values.put(SearchHistoryDatabaseHelper.COL_SEARCHED_AT, now);
        values.put(SearchHistoryDatabaseHelper.COL_EXPIRES_AT, expiry);
        db.insert(SearchHistoryDatabaseHelper.TABLE_HISTORY, null, values);

        trimToMaxItems(MAX_CACHE_ITEMS);
    }

    @NonNull
    public List<SearchHistoryItem> loadRecentHistory(int limit) throws GeneralSecurityException {
        cleanupExpiredHistory();
        int safeLimit = Math.min(Math.max(limit, 1), MAX_CACHE_ITEMS);

        SQLiteQueryBuilder qb = createStrictQueryBuilder();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = qb.query(
                db,
                HISTORY_PROJECTION,
                SearchHistoryDatabaseHelper.COL_EXPIRES_AT + " > ?",
                new String[]{String.valueOf(System.currentTimeMillis())},
                null,
                null,
                SearchHistoryDatabaseHelper.COL_SEARCHED_AT + " DESC",
                String.valueOf(safeLimit)
        );

        List<SearchHistoryItem> result = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(SearchHistoryDatabaseHelper.COL_ID));
                String iv = cursor.getString(cursor.getColumnIndexOrThrow(SearchHistoryDatabaseHelper.COL_QUERY_IV));
                String cipher = cursor.getString(cursor.getColumnIndexOrThrow(SearchHistoryDatabaseHelper.COL_QUERY_CIPHER));
                long searchedAt = cursor.getLong(cursor.getColumnIndexOrThrow(SearchHistoryDatabaseHelper.COL_SEARCHED_AT));
                long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(SearchHistoryDatabaseHelper.COL_EXPIRES_AT));
                String query = cryptoManager.decrypt(iv, cipher);
                result.add(new SearchHistoryItem(id, query, searchedAt, expiresAt));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public void cleanupExpiredHistory() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                SearchHistoryDatabaseHelper.TABLE_HISTORY,
                SearchHistoryDatabaseHelper.COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(System.currentTimeMillis())}
        );
    }

    public void clearAllHistory() throws GeneralSecurityException {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(SearchHistoryDatabaseHelper.TABLE_HISTORY, null, null);
        cryptoManager.invalidateKey();
    }

    private void trimToMaxItems(int maxItems) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String subQuery = "SELECT " + SearchHistoryDatabaseHelper.COL_ID +
                " FROM " + SearchHistoryDatabaseHelper.TABLE_HISTORY +
                " ORDER BY " + SearchHistoryDatabaseHelper.COL_SEARCHED_AT + " DESC" +
                " LIMIT -1 OFFSET " + maxItems;
        db.delete(
                SearchHistoryDatabaseHelper.TABLE_HISTORY,
                SearchHistoryDatabaseHelper.COL_ID + " IN (" + subQuery + ")",
                null
        );
    }

    private SQLiteQueryBuilder createStrictQueryBuilder() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(SearchHistoryDatabaseHelper.TABLE_HISTORY);
        Map<String, String> projectionMap = new HashMap<>();
        projectionMap.put(SearchHistoryDatabaseHelper.COL_ID, SearchHistoryDatabaseHelper.COL_ID);
        projectionMap.put(SearchHistoryDatabaseHelper.COL_QUERY_IV, SearchHistoryDatabaseHelper.COL_QUERY_IV);
        projectionMap.put(SearchHistoryDatabaseHelper.COL_QUERY_CIPHER, SearchHistoryDatabaseHelper.COL_QUERY_CIPHER);
        projectionMap.put(SearchHistoryDatabaseHelper.COL_SEARCHED_AT, SearchHistoryDatabaseHelper.COL_SEARCHED_AT);
        projectionMap.put(SearchHistoryDatabaseHelper.COL_EXPIRES_AT, SearchHistoryDatabaseHelper.COL_EXPIRES_AT);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true);
        return qb;
    }
}

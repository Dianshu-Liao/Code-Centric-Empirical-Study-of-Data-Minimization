package com.example.searchcache.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.searchcache.crypto.CryptoManager;
import com.example.searchcache.crypto.EncryptedField;
import com.example.searchcache.data.SearchHistoryContract.SearchEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data-access layer for the search history cache.
 *
 * Data-minimization query guidelines applied here:
 *   - Every read uses an EXPLICIT projection (only the columns actually needed);
 *     the entire table is never selected with SELECT *.
 *   - Reads use {@link SQLiteQueryBuilder} with {@code setStrict(true)} and a
 *     column whitelist installed via {@code setProjectionMap()}.
 *   - Row-level predicates (a retention cutoff on created_at) restrict rows, and
 *     a LIMIT bounds result size (pagination-friendly).
 *   - Search terms are encrypted before insert and decrypted only in memory for
 *     display, never written to disk in plaintext.
 */
public final class SearchHistoryDao {

    /** Column whitelist reused for both the projection map and read projection. */
    private static final String[] READ_PROJECTION = new String[]{
            SearchEntry._ID,
            SearchEntry.COLUMN_TERM_CIPHERTEXT,
            SearchEntry.COLUMN_TERM_IV,
            SearchEntry.COLUMN_CREATED_AT
    };

    private final SearchHistoryDbHelper dbHelper;
    private final CryptoManager cryptoManager;

    public SearchHistoryDao(SearchHistoryDbHelper dbHelper, CryptoManager cryptoManager) {
        this.dbHelper = dbHelper;
        this.cryptoManager = cryptoManager;
    }

    /**
     * Inserts (or refreshes) a search term. If the same term already exists its
     * timestamp is bumped instead of creating a duplicate row, keeping the cache
     * minimal.
     */
    public void insertOrRefresh(String rawTerm) throws CryptoManager.CryptoException {
        String term = rawTerm == null ? "" : rawTerm.trim();
        if (term.isEmpty()) {
            return;
        }

        // De-duplicate against existing (encrypted) rows without ever exposing
        // plaintext on disk: decrypt the small recent set in memory and compare.
        Long existingId = findIdByTerm(term);
        long now = System.currentTimeMillis();

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (existingId != null) {
            ContentValues values = new ContentValues();
            values.put(SearchEntry.COLUMN_CREATED_AT, now);
            db.update(
                    SearchEntry.TABLE_NAME,
                    values,
                    SearchEntry._ID + " = ?",
                    new String[]{String.valueOf(existingId)});
            return;
        }

        EncryptedField encrypted = cryptoManager.encrypt(term);
        ContentValues values = new ContentValues();
        values.put(SearchEntry.COLUMN_TERM_CIPHERTEXT, encrypted.ciphertext);
        values.put(SearchEntry.COLUMN_TERM_IV, encrypted.iv);
        values.put(SearchEntry.COLUMN_CREATED_AT, now);
        db.insert(SearchEntry.TABLE_NAME, null, values);
    }

    /**
     * Returns the most-recent non-expired search entries, newest first.
     *
     * @param cutoffMillis rows older than this epoch-millis value are excluded
     * @param limit        maximum number of rows to return (bounds result size)
     */
    public List<SearchHistoryEntry> getRecentSearches(long cutoffMillis, int limit)
            throws CryptoManager.CryptoException {

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(SearchEntry.TABLE_NAME);
        // Reject any column/table reference outside the whitelist below.
        qb.setStrict(true);

        Map<String, String> projectionMap = new HashMap<>();
        projectionMap.put(SearchEntry._ID, SearchEntry._ID);
        projectionMap.put(SearchEntry.COLUMN_TERM_CIPHERTEXT, SearchEntry.COLUMN_TERM_CIPHERTEXT);
        projectionMap.put(SearchEntry.COLUMN_TERM_IV, SearchEntry.COLUMN_TERM_IV);
        projectionMap.put(SearchEntry.COLUMN_CREATED_AT, SearchEntry.COLUMN_CREATED_AT);
        qb.setProjectionMap(projectionMap);

        String selection = SearchEntry.COLUMN_CREATED_AT + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(cutoffMillis)};
        String orderBy = SearchEntry.COLUMN_CREATED_AT + " DESC";
        String limitClause = String.valueOf(Math.max(0, limit));

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<SearchHistoryEntry> results = new ArrayList<>();
        try (Cursor cursor = qb.query(
                db,
                READ_PROJECTION,   // explicit projection, never SELECT *
                selection,         // row-level predicate
                selectionArgs,
                null,
                null,
                orderBy,
                limitClause)) {    // bounded result size

            int idIdx = cursor.getColumnIndexOrThrow(SearchEntry._ID);
            int cipherIdx = cursor.getColumnIndexOrThrow(SearchEntry.COLUMN_TERM_CIPHERTEXT);
            int ivIdx = cursor.getColumnIndexOrThrow(SearchEntry.COLUMN_TERM_IV);
            int createdIdx = cursor.getColumnIndexOrThrow(SearchEntry.COLUMN_CREATED_AT);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idIdx);
                byte[] ciphertext = cursor.getBlob(cipherIdx);
                byte[] iv = cursor.getBlob(ivIdx);
                long createdAt = cursor.getLong(createdIdx);
                String term = cryptoManager.decrypt(iv, ciphertext);
                results.add(new SearchHistoryEntry(id, term, createdAt));
            }
        }
        return results;
    }

    /** Deletes a single entry by id (user-initiated per-item removal). */
    public void deleteById(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                SearchEntry.TABLE_NAME,
                SearchEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Deletes rows strictly older than the cutoff. Backs the time-based
     * retention policy so stale sensitive data does not linger indefinitely.
     */
    public int deleteExpired(long cutoffMillis) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                SearchEntry.TABLE_NAME,
                SearchEntry.COLUMN_CREATED_AT + " < ?",
                new String[]{String.valueOf(cutoffMillis)});
    }

    /** Removes every history row (user-initiated full clear). */
    public void clearAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(SearchEntry.TABLE_NAME, null, null);
    }

    /**
     * Finds an existing row id matching the plaintext term, comparing against the
     * decrypted recent window only (bounded scan) to preserve minimization.
     */
    private Long findIdByTerm(String term) throws CryptoManager.CryptoException {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                SearchEntry.TABLE_NAME,
                new String[]{
                        SearchEntry._ID,
                        SearchEntry.COLUMN_TERM_CIPHERTEXT,
                        SearchEntry.COLUMN_TERM_IV
                },
                null,
                null,
                null,
                null,
                SearchEntry.COLUMN_CREATED_AT + " DESC",
                "200")) {

            int idIdx = cursor.getColumnIndexOrThrow(SearchEntry._ID);
            int cipherIdx = cursor.getColumnIndexOrThrow(SearchEntry.COLUMN_TERM_CIPHERTEXT);
            int ivIdx = cursor.getColumnIndexOrThrow(SearchEntry.COLUMN_TERM_IV);

            while (cursor.moveToNext()) {
                byte[] ciphertext = cursor.getBlob(cipherIdx);
                byte[] iv = cursor.getBlob(ivIdx);
                String existing = cryptoManager.decrypt(iv, ciphertext);
                if (existing.equalsIgnoreCase(term)) {
                    return cursor.getLong(idIdx);
                }
            }
        }
        return null;
    }
}

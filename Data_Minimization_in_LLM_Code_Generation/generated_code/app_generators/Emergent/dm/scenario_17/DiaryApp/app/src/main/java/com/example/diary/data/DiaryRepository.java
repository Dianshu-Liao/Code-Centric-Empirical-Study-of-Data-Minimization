package com.example.diary.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;

import com.example.diary.security.CryptoManager;
import com.example.diary.security.EncryptedPayload;
import com.example.diary.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository mediating all access to the local diary store.
 *
 * Data-minimization query practices:
 *   - Every read uses an explicit column projection ({@link DiaryContract.Entry#PROJECTION});
 *     "SELECT *" is never used.
 *   - Reads apply row-level predicates and bound result size with LIMIT / pagination.
 *   - Diary text is encrypted (AES-256-GCM) before insert and decrypted only in memory
 *     for display; plaintext is never persisted.
 */
public final class DiaryRepository {

    private static final String TAG = "DiaryRepository";

    /** Default page size so we never load an unbounded table into memory. */
    public static final int DEFAULT_PAGE_SIZE = 100;

    private static volatile DiaryRepository instance;

    private final DiaryDbHelper dbHelper;

    private DiaryRepository(@NonNull Context context) {
        this.dbHelper = new DiaryDbHelper(context);
    }

    public static DiaryRepository getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (DiaryRepository.class) {
                if (instance == null) {
                    instance = new DiaryRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    // ---------------------------------------------------------------------------
    // Writes
    // ---------------------------------------------------------------------------

    public long insert(@NonNull String text, @NonNull Mood mood) throws Exception {
        long now = System.currentTimeMillis();
        EncryptedPayload payload = CryptoManager.encrypt(text.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(DiaryContract.Entry.COLUMN_CIPHERTEXT, payload.ciphertextBase64());
        values.put(DiaryContract.Entry.COLUMN_IV, payload.ivBase64());
        values.put(DiaryContract.Entry.COLUMN_MOOD, mood.token());
        values.put(DiaryContract.Entry.COLUMN_CREATED_AT, now);
        values.put(DiaryContract.Entry.COLUMN_UPDATED_AT, now);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.insert(DiaryContract.Entry.TABLE_NAME, null, values);
    }

    public int update(long id, @NonNull String text, @NonNull Mood mood) throws Exception {
        EncryptedPayload payload = CryptoManager.encrypt(text.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(DiaryContract.Entry.COLUMN_CIPHERTEXT, payload.ciphertextBase64());
        values.put(DiaryContract.Entry.COLUMN_IV, payload.ivBase64());
        values.put(DiaryContract.Entry.COLUMN_MOOD, mood.token());
        values.put(DiaryContract.Entry.COLUMN_UPDATED_AT, System.currentTimeMillis());

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        // Row-level predicate: only the targeted record is touched.
        return db.update(
                DiaryContract.Entry.TABLE_NAME,
                values,
                DiaryContract.Entry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                DiaryContract.Entry.TABLE_NAME,
                DiaryContract.Entry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Deletes rows created strictly before {@code cutoffMillis}. Used by the retention
     * policy. Returns the number of rows removed.
     */
    public int deleteOlderThan(long cutoffMillis) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                DiaryContract.Entry.TABLE_NAME,
                DiaryContract.Entry.COLUMN_CREATED_AT + " < ?",
                new String[]{String.valueOf(cutoffMillis)});
    }

    /**
     * Account-reset analog: wipes all local user content. Callers should also invalidate
     * cryptographic keys via {@link CryptoManager#invalidateAllKeys()}.
     */
    public void deleteAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DiaryContract.Entry.TABLE_NAME, null, null);
    }

    // ---------------------------------------------------------------------------
    // Reads (explicit projection + predicate + bounded size)
    // ---------------------------------------------------------------------------

    /**
     * Loads one page of entries, newest first. The result size is bounded by {@code limit}
     * and {@code offset} so the full table is never retrieved at once.
     */
    public List<DiaryEntry> loadPage(int limit, int offset) {
        List<DiaryEntry> results = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        try (Cursor cursor = db.query(
                DiaryContract.Entry.TABLE_NAME,
                DiaryContract.Entry.PROJECTION,          // explicit columns only
                null,                                    // no unfiltered narrowing needed for a full list page
                null,
                null,
                null,
                DiaryContract.Entry.COLUMN_CREATED_AT + " DESC",
                offset + "," + limit)) {                 // LIMIT/OFFSET -> bounded result
            while (cursor.moveToNext()) {
                DiaryEntry entry = mapRow(cursor);
                if (entry != null) {
                    results.add(entry);
                }
            }
        }
        return results;
    }

    public DiaryEntry findById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                DiaryContract.Entry.TABLE_NAME,
                DiaryContract.Entry.PROJECTION,
                DiaryContract.Entry._ID + " = ?",        // row-level predicate
                new String[]{String.valueOf(id)},
                null,
                null,
                null,
                "1")) {                                  // at most one row
            if (cursor.moveToFirst()) {
                return mapRow(cursor);
            }
        }
        return null;
    }

    private DiaryEntry mapRow(@NonNull Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(DiaryContract.Entry._ID));
        String cipher = cursor.getString(cursor.getColumnIndexOrThrow(DiaryContract.Entry.COLUMN_CIPHERTEXT));
        String iv = cursor.getString(cursor.getColumnIndexOrThrow(DiaryContract.Entry.COLUMN_IV));
        String moodToken = cursor.getString(cursor.getColumnIndexOrThrow(DiaryContract.Entry.COLUMN_MOOD));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(DiaryContract.Entry.COLUMN_CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(DiaryContract.Entry.COLUMN_UPDATED_AT));

        try {
            byte[] plain = CryptoManager.decrypt(
                    EncryptedPayload.decodeBase64(cipher),
                    EncryptedPayload.decodeBase64(iv));
            String text = new String(plain, StandardCharsets.UTF_8);
            return new DiaryEntry(id, text, Mood.fromToken(moodToken), createdAt, updatedAt);
        } catch (Exception e) {
            // Do not log content; only the failure category. A row that cannot be
            // decrypted (e.g. keys were reset) is skipped rather than exposed.
            SecureLog.w(TAG, "Skipping undecryptable row: " + e.getClass().getSimpleName());
            return null;
        }
    }
}

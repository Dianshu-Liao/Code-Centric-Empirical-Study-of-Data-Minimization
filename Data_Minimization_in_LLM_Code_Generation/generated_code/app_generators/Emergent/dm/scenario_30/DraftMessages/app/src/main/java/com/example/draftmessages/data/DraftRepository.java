package com.example.draftmessages.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.draftmessages.crypto.CryptoManager;
import com.example.draftmessages.data.DraftContract.DraftEntry;
import com.example.draftmessages.util.SecureLog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Single access point for draft persistence.
 *
 * Data minimization guidelines followed:
 *  - Every query uses an EXPLICIT column projection (never "SELECT *").
 *  - Read/delete operations use row-level selection predicates with bound args.
 *  - List reads are bounded with LIMIT/OFFSET pagination.
 *  - Draft bodies are encrypted (AES-GCM) before insertion and decrypted only
 *    in memory when needed.
 *  - A time-based retention policy purges stale drafts; cleanup on reset removes
 *    all rows AND invalidates the encryption key.
 */
public final class DraftRepository {

    private static final String TAG = "DraftRepository";

    /** Retention window: drafts untouched for longer than this are purged. */
    private static final long RETENTION_MILLIS = TimeUnit.DAYS.toMillis(30);

    /** Explicit projection for list views (no content decryption cost per row). */
    private static final String[] LIST_PROJECTION = new String[]{
            DraftEntry._ID,
            DraftEntry.COLUMN_CONTENT,
            DraftEntry.COLUMN_CREATED_AT,
            DraftEntry.COLUMN_UPDATED_AT
    };

    private final DraftDbHelper dbHelper;

    public DraftRepository(Context context) {
        this.dbHelper = new DraftDbHelper(context.getApplicationContext());
    }

    /**
     * Inserts a new draft or updates an existing one. Returns the row id, or
     * {@link Draft#NO_ID} on failure.
     */
    public long saveDraft(long id, String plainContent) {
        try {
            byte[] cipher = CryptoManager.encrypt(plainContent);
            long now = System.currentTimeMillis();

            ContentValues values = new ContentValues();
            values.put(DraftEntry.COLUMN_CONTENT, cipher);
            values.put(DraftEntry.COLUMN_UPDATED_AT, now);

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            if (id == Draft.NO_ID) {
                values.put(DraftEntry.COLUMN_CREATED_AT, now);
                return db.insert(DraftEntry.TABLE_NAME, null, values);
            } else {
                db.update(
                        DraftEntry.TABLE_NAME,
                        values,
                        DraftEntry._ID + " = ?",
                        new String[]{String.valueOf(id)});
                return id;
            }
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to save draft", e);
            return Draft.NO_ID;
        }
    }

    /**
     * Loads a single draft by id using a row-level predicate and LIMIT 1.
     */
    public Draft getDraft(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                DraftEntry.TABLE_NAME,
                LIST_PROJECTION,
                DraftEntry._ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null,
                "1")) {
            if (cursor.moveToFirst()) {
                return fromCursor(cursor);
            }
        }
        return null;
    }

    /**
     * Returns a bounded, paginated page of drafts, newest first.
     */
    public List<Draft> listDrafts(int limit, int offset) {
        List<Draft> drafts = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String limitClause = offset + "," + limit;
        try (Cursor cursor = db.query(
                DraftEntry.TABLE_NAME,
                LIST_PROJECTION,
                null,
                null,
                null,
                null,
                DraftEntry.COLUMN_UPDATED_AT + " DESC",
                limitClause)) {
            while (cursor.moveToNext()) {
                Draft draft = fromCursor(cursor);
                if (draft != null) {
                    drafts.add(draft);
                }
            }
        }
        return drafts;
    }

    /**
     * Deletes a single draft (e.g. after the user sends or discards it).
     */
    public void deleteDraft(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                DraftEntry.TABLE_NAME,
                DraftEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Time-based retention: purge drafts not updated within the retention window.
     * Intended to run on app start.
     */
    public int deleteExpired() {
        long cutoff = System.currentTimeMillis() - RETENTION_MILLIS;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int removed = db.delete(
                DraftEntry.TABLE_NAME,
                DraftEntry.COLUMN_UPDATED_AT + " < ?",
                new String[]{String.valueOf(cutoff)});
        if (removed > 0) {
            SecureLog.d(TAG, "Retention purge removed " + removed + " expired drafts");
        }
        return removed;
    }

    /**
     * Full local data reset: clears every row and invalidates the crypto key so
     * no ciphertext remains recoverable. Covers logout / account-reset scenarios.
     */
    public void deleteAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DraftEntry.TABLE_NAME, null, null);
        CryptoManager.deleteKey();
    }

    private Draft fromCursor(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(DraftEntry._ID));
        byte[] cipher = cursor.getBlob(cursor.getColumnIndexOrThrow(DraftEntry.COLUMN_CONTENT));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(DraftEntry.COLUMN_CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(DraftEntry.COLUMN_UPDATED_AT));
        try {
            String content = CryptoManager.decrypt(cipher);
            return new Draft(id, content, createdAt, updatedAt);
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to decrypt draft " + id, e);
            return null;
        }
    }
}

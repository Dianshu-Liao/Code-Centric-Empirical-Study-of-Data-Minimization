package com.example.securenotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.securenotes.crypto.CryptoManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access for notes.
 *
 * Compliance (app-local database minimization):
 *  - Reads use {@link SQLiteQueryBuilder} with {@code setStrict(true)} and a
 *    column whitelist via {@code setProjectionMap()}.
 *  - Every read specifies an EXPLICIT projection (never {@code SELECT *}).
 *  - Row-level predicates (selection clauses) and a bounded {@code LIMIT}
 *    (pagination) cap result size.
 *  - Note text is encrypted before insert and decrypted only in memory.
 *  - Retention: {@link #purgeExpired(int)} enforces time-based expiry.
 *  - {@link #clearAll()} supports full cleanup on reset.
 */
public final class NotesRepository {

    private static final int PAGE_SIZE = 50;

    /** Column whitelist: only these columns may ever be projected. */
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(NotesContract.COL_ID, NotesContract.COL_ID);
        PROJECTION_MAP.put(NotesContract.COL_TITLE, NotesContract.COL_TITLE);
        PROJECTION_MAP.put(NotesContract.COL_BODY, NotesContract.COL_BODY);
        PROJECTION_MAP.put(NotesContract.COL_CREATED_AT, NotesContract.COL_CREATED_AT);
        PROJECTION_MAP.put(NotesContract.COL_UPDATED_AT, NotesContract.COL_UPDATED_AT);
    }

    private final NotesDbHelper helper;
    private final CryptoManager crypto;

    public NotesRepository(Context context) {
        this.helper = new NotesDbHelper(context);
        this.crypto = new CryptoManager();
    }

    /** Returns a bounded, paginated page of notes (newest first). */
    public List<Note> getNotesPage(int page) {
        // Explicit projection — request exactly the columns the list needs.
        String[] projection = {
                NotesContract.COL_ID,
                NotesContract.COL_TITLE,
                NotesContract.COL_BODY,
                NotesContract.COL_UPDATED_AT
        };

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NotesContract.TABLE);
        qb.setStrict(true);                 // reject SQL injected via projection/selection
        qb.setProjectionMap(PROJECTION_MAP); // column whitelisting

        int offset = Math.max(page, 0) * PAGE_SIZE;
        String limit = offset + "," + PAGE_SIZE; // bound result size (pagination)

        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = qb.query(
                db,
                projection,
                null,                 // no row filter for the full list
                null,
                null,
                null,
                NotesContract.COL_UPDATED_AT + " DESC",
                limit)) {

            int idIdx = c.getColumnIndexOrThrow(NotesContract.COL_ID);
            int titleIdx = c.getColumnIndexOrThrow(NotesContract.COL_TITLE);
            int bodyIdx = c.getColumnIndexOrThrow(NotesContract.COL_BODY);
            int updatedIdx = c.getColumnIndexOrThrow(NotesContract.COL_UPDATED_AT);

            while (c.moveToNext()) {
                notes.add(new Note(
                        c.getLong(idIdx),
                        crypto.decrypt(c.getString(titleIdx)),
                        crypto.decrypt(c.getString(bodyIdx)),
                        0L,
                        c.getLong(updatedIdx)));
            }
        }
        return notes;
    }

    /** Loads a single note by id with an explicit projection and row predicate. */
    public Note getNote(long id) {
        String[] projection = {
                NotesContract.COL_ID,
                NotesContract.COL_TITLE,
                NotesContract.COL_BODY,
                NotesContract.COL_CREATED_AT,
                NotesContract.COL_UPDATED_AT
        };

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NotesContract.TABLE);
        qb.setStrict(true);
        qb.setProjectionMap(PROJECTION_MAP);

        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = qb.query(
                db,
                projection,
                NotesContract.COL_ID + " = ?",          // row-level predicate
                new String[]{String.valueOf(id)},
                null,
                null,
                null,
                "1")) {                                  // at most one row
            if (c.moveToFirst()) {
                return new Note(
                        c.getLong(c.getColumnIndexOrThrow(NotesContract.COL_ID)),
                        crypto.decrypt(c.getString(c.getColumnIndexOrThrow(NotesContract.COL_TITLE))),
                        crypto.decrypt(c.getString(c.getColumnIndexOrThrow(NotesContract.COL_BODY))),
                        c.getLong(c.getColumnIndexOrThrow(NotesContract.COL_CREATED_AT)),
                        c.getLong(c.getColumnIndexOrThrow(NotesContract.COL_UPDATED_AT)));
            }
        }
        return null;
    }

    public long insert(String title, String body) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(NotesContract.COL_TITLE, crypto.encrypt(title));
        values.put(NotesContract.COL_BODY, crypto.encrypt(body));
        values.put(NotesContract.COL_CREATED_AT, now);
        values.put(NotesContract.COL_UPDATED_AT, now);
        return helper.getWritableDatabase().insert(NotesContract.TABLE, null, values);
    }

    public void update(long id, String title, String body) {
        ContentValues values = new ContentValues();
        values.put(NotesContract.COL_TITLE, crypto.encrypt(title));
        values.put(NotesContract.COL_BODY, crypto.encrypt(body));
        values.put(NotesContract.COL_UPDATED_AT, System.currentTimeMillis());
        helper.getWritableDatabase().update(
                NotesContract.TABLE, values,
                NotesContract.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        helper.getWritableDatabase().delete(
                NotesContract.TABLE,
                NotesContract.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Time-based retention. Deletes notes not updated within {@code retentionDays}.
     * A value of 0 means "keep forever" (feature disabled).
     */
    public int purgeExpired(int retentionDays) {
        if (retentionDays <= 0) {
            return 0;
        }
        long cutoff = System.currentTimeMillis() - (long) retentionDays * 86_400_000L;
        return helper.getWritableDatabase().delete(
                NotesContract.TABLE,
                NotesContract.COL_UPDATED_AT + " < ?",
                new String[]{String.valueOf(cutoff)});
    }

    /** Full cleanup for data reset (invoked from "Clear all data"). */
    public void clearAll() {
        helper.getWritableDatabase().delete(NotesContract.TABLE, null, null);
        // Also drop the encryption key so residual ciphertext is unrecoverable.
        crypto.destroyKey();
    }
}

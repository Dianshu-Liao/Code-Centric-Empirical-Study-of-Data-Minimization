package com.example.encryptednotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.encryptednotes.crypto.CryptoManager;
import com.example.encryptednotes.crypto.KeyStoreManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Data access layer that encrypts on write, decrypts on read, and enforces
 * data-minimization on every query.
 *
 * Query minimization techniques used here:
 * <ul>
 *   <li>Explicit column projections ({@link NoteContract#LIST_PROJECTION} /
 *       {@link NoteContract#DETAIL_PROJECTION}) — never {@code SELECT *}.</li>
 *   <li>{@link SQLiteQueryBuilder#setProjectionMap} column whitelisting +
 *       {@link SQLiteQueryBuilder#setStrict}(true) to reject unexpected
 *       columns/selections.</li>
 *   <li>Row-level predicates (only non-expired rows) and a bounded
 *       {@code LIMIT} to avoid retrieving entire tables.</li>
 * </ul>
 *
 * Retention: every row carries an {@code expires_at}. {@link #purgeExpired()}
 * removes stale sensitive data based on time. {@link #wipeAll()} performs a
 * full cleanup (all rows + the master key) on logout / reset.
 */
public final class NoteRepository {

    /** Default time-to-live for a note (30 days). */
    public static final long DEFAULT_TTL_MS = 30L * 24 * 60 * 60 * 1000;
    private static final int MAX_LIST_ROWS = 500;

    private final NoteDbHelper helper;

    public NoteRepository(Context context) {
        this.helper = new NoteDbHelper(context);
    }

    // ---------------------------------------------------------------- writes

    public long insert(String title, String body) throws Exception {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(NoteContract.COL_TITLE_ENC, CryptoManager.encrypt(title));
        values.put(NoteContract.COL_BODY_ENC, CryptoManager.encrypt(body));
        values.put(NoteContract.COL_CREATED_AT, now);
        values.put(NoteContract.COL_UPDATED_AT, now);
        values.put(NoteContract.COL_EXPIRES_AT, now + DEFAULT_TTL_MS);
        return helper.getWritableDatabase().insert(NoteContract.TABLE, null, values);
    }

    public void update(long id, String title, String body) throws Exception {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(NoteContract.COL_TITLE_ENC, CryptoManager.encrypt(title));
        values.put(NoteContract.COL_BODY_ENC, CryptoManager.encrypt(body));
        values.put(NoteContract.COL_UPDATED_AT, now);
        values.put(NoteContract.COL_EXPIRES_AT, now + DEFAULT_TTL_MS);
        helper.getWritableDatabase().update(
                NoteContract.TABLE, values,
                NoteContract._ID + " = ?",
                new String[] { String.valueOf(id) });
    }

    public void delete(long id) {
        helper.getWritableDatabase().delete(
                NoteContract.TABLE,
                NoteContract._ID + " = ?",
                new String[] { String.valueOf(id) });
    }

    // ----------------------------------------------------------------- reads

    /** Titles only, non-expired, newest first, bounded by LIMIT. */
    public List<Note> listNotes() throws Exception {
        purgeExpired();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteContract.TABLE);
        qb.setProjectionMap(NoteContract.PROJECTION_MAP);
        qb.setStrict(true);

        String selection = NoteContract.COL_EXPIRES_AT + " > ?";
        String[] args = { String.valueOf(System.currentTimeMillis()) };

        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = qb.query(
                db,
                NoteContract.LIST_PROJECTION,
                selection, args,
                /* groupBy */ null, /* having */ null,
                NoteContract.COL_UPDATED_AT + " DESC",
                String.valueOf(MAX_LIST_ROWS))) {

            int idxId = c.getColumnIndexOrThrow(NoteContract._ID);
            int idxTitle = c.getColumnIndexOrThrow(NoteContract.COL_TITLE_ENC);
            int idxUpdated = c.getColumnIndexOrThrow(NoteContract.COL_UPDATED_AT);

            while (c.moveToNext()) {
                String title = CryptoManager.decrypt(c.getBlob(idxTitle));
                notes.add(new Note(
                        c.getLong(idxId), title, null, c.getLong(idxUpdated)));
            }
        }
        return notes;
    }

    /** Single note with decrypted body, using a minimal detail projection. */
    public Note getNote(long id) throws Exception {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteContract.TABLE);
        qb.setProjectionMap(NoteContract.PROJECTION_MAP);
        qb.setStrict(true);

        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = qb.query(
                db,
                NoteContract.DETAIL_PROJECTION,
                NoteContract._ID + " = ?",
                new String[] { String.valueOf(id) },
                null, null, null,
                /* LIMIT */ "1")) {

            if (!c.moveToFirst()) {
                return null;
            }
            String title = CryptoManager.decrypt(
                    c.getBlob(c.getColumnIndexOrThrow(NoteContract.COL_TITLE_ENC)));
            String body = CryptoManager.decrypt(
                    c.getBlob(c.getColumnIndexOrThrow(NoteContract.COL_BODY_ENC)));
            long updated = c.getLong(c.getColumnIndexOrThrow(NoteContract.COL_UPDATED_AT));
            return new Note(id, title, body, updated);
        }
    }

    // ------------------------------------------------------------- retention

    /** Time-based expiry of stale sensitive records. */
    public int purgeExpired() {
        return helper.getWritableDatabase().delete(
                NoteContract.TABLE,
                NoteContract.COL_EXPIRES_AT + " <= ?",
                new String[] { String.valueOf(System.currentTimeMillis()) });
    }

    /**
     * Full cleanup for logout / account reset: removes every note row AND the
     * master key so that no residual sensitive data or usable key remains.
     */
    public void wipeAll() throws Exception {
        helper.getWritableDatabase().delete(NoteContract.TABLE, null, null);
        KeyStoreManager.deleteKey();
    }
}

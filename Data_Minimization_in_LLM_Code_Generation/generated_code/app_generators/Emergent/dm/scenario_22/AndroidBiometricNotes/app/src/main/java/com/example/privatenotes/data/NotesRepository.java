package com.example.privatenotes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.privatenotes.crypto.AesGcm;
import com.example.privatenotes.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access for encrypted notes and the wrapped-DEK metadata.
 *
 * Data-minimization measures applied to every query:
 *  - Explicit column projections only (never SELECT *).
 *  - Row-level selection predicates (e.g. non-expired rows, id = ?).
 *  - LIMIT / bounded result sizes.
 *  - Reads go through {@link SQLiteQueryBuilder} with a column whitelist
 *    ({@code setProjectionMap}) and {@code setStrict(true)}.
 *  - Time-based expiry: rows past {@code expires_at} are purged.
 */
public final class NotesRepository {

    private static final String TAG = "NotesRepository";

    // Retention window for locally stored sensitive notes.
    private static final long RETENTION_MS = 90L * 24 * 60 * 60 * 1000; // 90 days
    private static final String MAX_ROWS = "500";
    private static final int META_ROW_ID = 1;

    // Whitelist of columns a SELECT is allowed to project (setStrict enforcement).
    private static final Map<String, String> NOTE_PROJECTION_MAP = new HashMap<>();
    static {
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_ID, NoteDbHelper.COL_ID);
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_TITLE_IV, NoteDbHelper.COL_TITLE_IV);
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_TITLE_CT, NoteDbHelper.COL_TITLE_CT);
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_BODY_IV, NoteDbHelper.COL_BODY_IV);
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_BODY_CT, NoteDbHelper.COL_BODY_CT);
        NOTE_PROJECTION_MAP.put(NoteDbHelper.COL_UPDATED_AT, NoteDbHelper.COL_UPDATED_AT);
    }

    private final NoteDbHelper helper;

    public NotesRepository(Context context) {
        this.helper = new NoteDbHelper(context);
    }

    // ---------------------------------------------------------------------
    // Wrapped DEK metadata
    // ---------------------------------------------------------------------

    public boolean isVaultInitialized() {
        return getWrappedDek() != null;
    }

    /** @return {iv, wrapped} or null if not yet initialized. */
    public byte[][] getWrappedDek() {
        SQLiteDatabase db = helper.getReadableDatabase();
        // Explicit projection + selection + LIMIT 1.
        try (Cursor c = db.query(
                NoteDbHelper.TABLE_META,
                new String[]{NoteDbHelper.COL_DEK_IV, NoteDbHelper.COL_DEK_WRAPPED},
                NoteDbHelper.COL_META_ID + " = ?",
                new String[]{String.valueOf(META_ROW_ID)},
                null, null, null, "1")) {
            if (c.moveToFirst()) {
                return new byte[][]{c.getBlob(0), c.getBlob(1)};
            }
            return null;
        }
    }

    public void saveWrappedDek(byte[] iv, byte[] wrapped) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.COL_META_ID, META_ROW_ID);
        values.put(NoteDbHelper.COL_DEK_IV, iv);
        values.put(NoteDbHelper.COL_DEK_WRAPPED, wrapped);
        db.insertWithOnConflict(NoteDbHelper.TABLE_META, null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------------------------------------------------------------------
    // Notes CRUD (all content encrypted with the in-memory DEK)
    // ---------------------------------------------------------------------

    /** Enforce time-based expiry: delete any note past its retention window. */
    public void purgeExpired() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(NoteDbHelper.TABLE_NOTES,
                NoteDbHelper.COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(System.currentTimeMillis())});
    }

    public List<Note> getAllNotes(byte[] dek) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NoteDbHelper.TABLE_NOTES);
        qb.setStrict(true);                       // reject anything outside the map
        qb.setProjectionMap(NOTE_PROJECTION_MAP); // column whitelist

        String[] projection = {
                NoteDbHelper.COL_ID,
                NoteDbHelper.COL_TITLE_IV, NoteDbHelper.COL_TITLE_CT,
                NoteDbHelper.COL_BODY_IV, NoteDbHelper.COL_BODY_CT,
                NoteDbHelper.COL_UPDATED_AT
        };

        try (Cursor c = qb.query(
                db,
                projection,
                NoteDbHelper.COL_EXPIRES_AT + " > ?",                 // non-expired rows only
                new String[]{String.valueOf(System.currentTimeMillis())},
                null, null,
                NoteDbHelper.COL_UPDATED_AT + " DESC",
                MAX_ROWS)) {                                          // bounded result size
            while (c.moveToNext()) {
                try {
                    long id = c.getLong(0);
                    String title = new String(
                            AesGcm.decrypt(dek, c.getBlob(1), c.getBlob(2)), StandardCharsets.UTF_8);
                    String body = new String(
                            AesGcm.decrypt(dek, c.getBlob(3), c.getBlob(4)), StandardCharsets.UTF_8);
                    long updatedAt = c.getLong(5);
                    notes.add(new Note(id, title, body, updatedAt));
                } catch (Exception e) {
                    // Integrity failure (tampered/undecryptable row): skip silently.
                    SecureLog.e(TAG, "skip undecryptable row", e);
                }
            }
        }
        return notes;
    }

    public void insertNote(byte[] dek, String title, String body) throws Exception {
        long now = System.currentTimeMillis();
        AesGcm.Sealed t = AesGcm.encrypt(dek, title.getBytes(StandardCharsets.UTF_8));
        AesGcm.Sealed b = AesGcm.encrypt(dek, body.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.COL_TITLE_IV, t.iv);
        values.put(NoteDbHelper.COL_TITLE_CT, t.ciphertext);
        values.put(NoteDbHelper.COL_BODY_IV, b.iv);
        values.put(NoteDbHelper.COL_BODY_CT, b.ciphertext);
        values.put(NoteDbHelper.COL_CREATED_AT, now);
        values.put(NoteDbHelper.COL_UPDATED_AT, now);
        values.put(NoteDbHelper.COL_EXPIRES_AT, now + RETENTION_MS);

        helper.getWritableDatabase().insert(NoteDbHelper.TABLE_NOTES, null, values);
    }

    public void updateNote(byte[] dek, long id, String title, String body) throws Exception {
        long now = System.currentTimeMillis();
        AesGcm.Sealed t = AesGcm.encrypt(dek, title.getBytes(StandardCharsets.UTF_8));
        AesGcm.Sealed b = AesGcm.encrypt(dek, body.getBytes(StandardCharsets.UTF_8));

        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.COL_TITLE_IV, t.iv);
        values.put(NoteDbHelper.COL_TITLE_CT, t.ciphertext);
        values.put(NoteDbHelper.COL_BODY_IV, b.iv);
        values.put(NoteDbHelper.COL_BODY_CT, b.ciphertext);
        values.put(NoteDbHelper.COL_UPDATED_AT, now);
        values.put(NoteDbHelper.COL_EXPIRES_AT, now + RETENTION_MS);

        helper.getWritableDatabase().update(NoteDbHelper.TABLE_NOTES, values,
                NoteDbHelper.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void deleteNote(long id) {
        helper.getWritableDatabase().delete(NoteDbHelper.TABLE_NOTES,
                NoteDbHelper.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Full local cleanup for logout / account-deletion / credential-reset.
     * Removes all notes AND the wrapped-key metadata across every local store.
     */
    public void wipeAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(NoteDbHelper.TABLE_NOTES, null, null);
        db.delete(NoteDbHelper.TABLE_META, null, null);
    }
}

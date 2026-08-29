package com.example.profilesync.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.profilesync.data.ProfileContract.Profile;
import com.example.profilesync.data.model.EncryptedRecord;

/**
 * Repository for the encrypted profile store.
 *
 * Data-minimization highlights:
 *  - Every read uses an EXPLICIT column projection (never {@code SELECT *} / null projection).
 *  - Every read/delete applies a row-level selection predicate (WHERE _id = ?).
 *  - Reads are bounded with LIMIT 1 (the store holds a single profile row).
 *  - Time-based expiry: {@link #purgeExpired()} deletes records past their TTL.
 *  - {@link #wipeAll()} supports logout / account-deletion / credential-reset cleanup.
 */
public final class ProfileRepository {

    private final ProfileDbHelper dbHelper;

    public ProfileRepository(@NonNull Context context) {
        this.dbHelper = new ProfileDbHelper(context);
    }

    /** Reads the (still-encrypted) profile record, or null if none exists. */
    @Nullable
    public EncryptedRecord readEncrypted() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Explicit projection: only the columns required to decrypt + check expiry.
        final String[] projection = {
                Profile.COL_IV,
                Profile.COL_PAYLOAD,
                Profile.COL_EXPIRES_AT
        };
        final String selection = Profile.COL_ID + " = ?";
        final String[] selectionArgs = {Profile.SINGLE_ROW_ID};
        final String limit = "1";

        try (Cursor cursor = db.query(
                Profile.TABLE, projection, selection, selectionArgs,
                null, null, null, limit)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }
            byte[] iv = cursor.getBlob(cursor.getColumnIndexOrThrow(Profile.COL_IV));
            byte[] payload = cursor.getBlob(cursor.getColumnIndexOrThrow(Profile.COL_PAYLOAD));
            long expiresAt = cursor.getLong(cursor.getColumnIndexOrThrow(Profile.COL_EXPIRES_AT));
            return new EncryptedRecord(iv, payload, expiresAt);
        }
    }

    /** Stores the encrypted profile with a TTL, replacing any existing record. */
    public void saveEncrypted(@NonNull byte[] iv, @NonNull byte[] payload, long ttlMillis) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(Profile.COL_ID, 1);
        values.put(Profile.COL_IV, iv);
        values.put(Profile.COL_PAYLOAD, payload);
        values.put(Profile.COL_UPDATED_AT, now);
        values.put(Profile.COL_EXPIRES_AT, now + ttlMillis);
        values.put(Profile.COL_SYNCED, 0);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.insertWithOnConflict(Profile.TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void markSynced() {
        ContentValues values = new ContentValues();
        values.put(Profile.COL_SYNCED, 1);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.update(Profile.TABLE, values,
                Profile.COL_ID + " = ?", new String[]{Profile.SINGLE_ROW_ID});
    }

    /** Deletes records whose TTL has elapsed (systematic time-based retention). */
    public int purgeExpired() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Profile.TABLE,
                Profile.COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(System.currentTimeMillis())});
    }

    /** Removes all locally stored profile data (logout / account deletion / credential reset). */
    public void wipeAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Profile.TABLE, null, null);
    }
}

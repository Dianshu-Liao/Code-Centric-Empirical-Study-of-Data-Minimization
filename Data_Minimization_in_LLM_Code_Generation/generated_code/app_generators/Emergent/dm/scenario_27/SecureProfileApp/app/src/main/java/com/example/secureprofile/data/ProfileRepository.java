package com.example.secureprofile.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.secureprofile.crypto.CryptoManager;
import com.example.secureprofile.crypto.KeystoreManager;
import com.example.secureprofile.model.UserProfile;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.SecretKey;

/**
 * Reads/writes the local profile store applying data-minimization at query time:
 *  - Column whitelisting via SQLiteQueryBuilder.setProjectionMap().
 *  - setStrict(true) to reject columns/expressions outside the whitelist.
 *  - Explicit projections (never SELECT *).
 *  - Row-level predicates (user id + not-expired) with bound parameters.
 *  - LIMIT to bound the result size.
 *  - Time-based expiry with automatic purge of stale rows.
 */
public final class ProfileRepository {

    private final ProfileDbHelper helper;

    /** Whitelist of columns any query is allowed to reference. */
    private static final Map<String, String> PROJECTION_MAP;

    static {
        Map<String, String> map = new HashMap<>();
        map.put(ProfileContract.Profile.COL_USER_ID, ProfileContract.Profile.COL_USER_ID);
        map.put(ProfileContract.Profile.COL_DISPLAY_NAME, ProfileContract.Profile.COL_DISPLAY_NAME);
        map.put(ProfileContract.Profile.COL_EMAIL_ENC, ProfileContract.Profile.COL_EMAIL_ENC);
        map.put(ProfileContract.Profile.COL_EMAIL_IV, ProfileContract.Profile.COL_EMAIL_IV);
        map.put(ProfileContract.Profile.COL_UPDATED_AT, ProfileContract.Profile.COL_UPDATED_AT);
        map.put(ProfileContract.Profile.COL_EXPIRES_AT, ProfileContract.Profile.COL_EXPIRES_AT);
        PROJECTION_MAP = Collections.unmodifiableMap(map);
    }

    public ProfileRepository(Context context) {
        this.helper = new ProfileDbHelper(context);
    }

    /**
     * Stores only the fields required for offline reuse. PII (email) is encrypted
     * with the AndroidKeyStore profile key before it touches disk.
     */
    public void saveProfile(UserProfile profile, long ttlMillis) throws Exception {
        SecretKey key = KeystoreManager.getOrCreateProfileKey();
        CryptoManager.Sealed sealed =
                CryptoManager.encrypt(key, profile.getEmail().getBytes("UTF-8"));

        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(ProfileContract.Profile.COL_USER_ID, profile.getUserId());
        values.put(ProfileContract.Profile.COL_DISPLAY_NAME, profile.getDisplayName());
        values.put(ProfileContract.Profile.COL_EMAIL_ENC, CryptoManager.toBase64(sealed.cipherText));
        values.put(ProfileContract.Profile.COL_EMAIL_IV, CryptoManager.toBase64(sealed.iv));
        values.put(ProfileContract.Profile.COL_UPDATED_AT, now);
        values.put(ProfileContract.Profile.COL_EXPIRES_AT, now + ttlMillis);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.insertWithOnConflict(
                ProfileContract.Profile.TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Loads a single, non-expired profile for the given user id, or null. */
    public UserProfile loadProfile(String userId) throws Exception {
        purgeExpired();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ProfileContract.Profile.TABLE);
        qb.setProjectionMap(PROJECTION_MAP); // column whitelisting
        qb.setStrict(true);                  // reject anything outside the whitelist

        String[] projection = {
                ProfileContract.Profile.COL_USER_ID,
                ProfileContract.Profile.COL_DISPLAY_NAME,
                ProfileContract.Profile.COL_EMAIL_ENC,
                ProfileContract.Profile.COL_EMAIL_IV
        };
        String selection = ProfileContract.Profile.COL_USER_ID + " = ? AND "
                + ProfileContract.Profile.COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = { userId, String.valueOf(System.currentTimeMillis()) };

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = qb.query(
                db,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                ProfileContract.Profile.COL_UPDATED_AT + " DESC",
                "1" /* LIMIT — bound result size */);

        try {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }
            String uid = cursor.getString(
                    cursor.getColumnIndexOrThrow(ProfileContract.Profile.COL_USER_ID));
            String name = cursor.getString(
                    cursor.getColumnIndexOrThrow(ProfileContract.Profile.COL_DISPLAY_NAME));
            String emailEnc = cursor.getString(
                    cursor.getColumnIndexOrThrow(ProfileContract.Profile.COL_EMAIL_ENC));
            String emailIv = cursor.getString(
                    cursor.getColumnIndexOrThrow(ProfileContract.Profile.COL_EMAIL_IV));

            SecretKey key = KeystoreManager.getOrCreateProfileKey();
            byte[] emailBytes = CryptoManager.decrypt(
                    key, CryptoManager.fromBase64(emailIv), CryptoManager.fromBase64(emailEnc));
            return new UserProfile(uid, name, new String(emailBytes, "UTF-8"));
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    /** Time-based cleanup: deletes rows whose retention window has elapsed. */
    public void purgeExpired() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(
                ProfileContract.Profile.TABLE,
                ProfileContract.Profile.COL_EXPIRES_AT + " <= ?",
                new String[]{ String.valueOf(System.currentTimeMillis()) });
    }

    /** Full profile cleanup on logout / account deletion. */
    public void clearAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(ProfileContract.Profile.TABLE, null, null);
    }
}

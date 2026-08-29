package com.example.securelogin.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.securelogin.crypto.CryptoManager;

import java.util.HashMap;
import java.util.Map;

/**
 * Data access for the credential table.
 *
 * Data-minimization query guidelines applied:
 *  - Reads use an explicit column projection (never SELECT *).
 *  - A row-level selection predicate restricts results to a single email.
 *  - LIMIT "1" bounds the result size.
 *  - {@link SQLiteQueryBuilder#setStrict(boolean)} + a projection map
 *    (column whitelist via {@code setProjectionMap}) reject any column not
 *    explicitly allowed, preventing over-broad reads.
 *  - Selection arguments are always parameterized (no string concatenation).
 */
public final class UserRepository {

    /** Whitelisted, projectable columns for read queries. */
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(UserDbHelper.COL_ID, UserDbHelper.COL_ID);
        PROJECTION_MAP.put(UserDbHelper.COL_SALT, UserDbHelper.COL_SALT);
        PROJECTION_MAP.put(UserDbHelper.COL_PWD_HASH_ENC, UserDbHelper.COL_PWD_HASH_ENC);
    }

    private final UserDbHelper dbHelper;

    public UserRepository(Context context) {
        this.dbHelper = new UserDbHelper(context);
    }

    /** Immutable holder for the minimal credential fields needed to verify a login. */
    public static final class Credential {
        public final byte[] salt;
        /** The PBKDF2 hash, already decrypted from its at-rest AES-GCM ciphertext. */
        public final byte[] passwordHash;

        Credential(byte[] salt, byte[] passwordHash) {
            this.salt = salt;
            this.passwordHash = passwordHash;
        }
    }

    /**
     * Creates an account. The password hash is encrypted with the keystore key
     * before being written. Returns false if the email already exists.
     */
    public boolean createUser(String email, byte[] salt, byte[] passwordHash) throws Exception {
        byte[] encryptedHash = CryptoManager.encrypt(passwordHash);

        ContentValues values = new ContentValues();
        values.put(UserDbHelper.COL_EMAIL, email);
        values.put(UserDbHelper.COL_SALT, salt);
        values.put(UserDbHelper.COL_PWD_HASH_ENC, encryptedHash);
        values.put(UserDbHelper.COL_CREATED_AT, System.currentTimeMillis());

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            long id = db.insertOrThrow(UserDbHelper.TABLE_USERS, null, values);
            return id != -1;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }

    /**
     * Fetches only the salt and encrypted hash for one email, or null if absent.
     * Enforces column whitelisting, strict mode, a row predicate and LIMIT 1.
     */
    public Credential findCredential(String email) throws Exception {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(UserDbHelper.TABLE_USERS);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        String[] projection = { UserDbHelper.COL_SALT, UserDbHelper.COL_PWD_HASH_ENC };
        String selection = UserDbHelper.COL_EMAIL + " = ?";
        String[] selectionArgs = { email };

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = qb.query(
                db, projection, selection, selectionArgs,
                /* groupBy */ null, /* having */ null, /* orderBy */ null,
                /* limit */ "1")) {

            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }
            byte[] salt = cursor.getBlob(cursor.getColumnIndexOrThrow(UserDbHelper.COL_SALT));
            byte[] encryptedHash =
                    cursor.getBlob(cursor.getColumnIndexOrThrow(UserDbHelper.COL_PWD_HASH_ENC));
            byte[] hash = CryptoManager.decrypt(encryptedHash);
            return new Credential(salt, hash);
        }
    }

    /**
     * Retention policy hook: wipes all locally stored credential rows. Invoked on
     * account deletion / credential reset alongside key invalidation.
     */
    public void wipeAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(UserDbHelper.TABLE_USERS, null, null);
    }
}

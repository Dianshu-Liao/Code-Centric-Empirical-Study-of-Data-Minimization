package com.example.securelogin.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for locally stored credentials.
 *
 * Data-minimization notes:
 *  - The table holds only the fields strictly required for local authentication:
 *    email, a per-user salt, the encrypted PBKDF2 hash, and creation time.
 *  - No password, no device identifier, no analytics columns are stored.
 *  - The encrypted-hash column stores AES-GCM ciphertext (see CryptoManager),
 *    so the credential material is encrypted at rest.
 */
public final class UserDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "secure_login.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_USERS = "users";
    public static final String COL_ID = "_id";
    public static final String COL_EMAIL = "email";
    public static final String COL_SALT = "salt";
    public static final String COL_PWD_HASH_ENC = "pwd_hash_enc";
    public static final String COL_CREATED_AT = "created_at";

    public UserDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                        + COL_SALT + " BLOB NOT NULL, "
                        + COL_PWD_HASH_ENC + " BLOB NOT NULL, "
                        + COL_CREATED_AT + " INTEGER NOT NULL"
                        + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }
}

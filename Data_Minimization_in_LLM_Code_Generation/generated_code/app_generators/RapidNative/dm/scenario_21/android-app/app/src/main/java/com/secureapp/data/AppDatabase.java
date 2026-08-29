package com.secureapp.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.secureapp.util.Logger;

/**
 * Minimal local SQLite database.
 *
 * - Explicitly defines required columns (no schema drift).
 * - Uses SQLiteQueryBuilder with setProjectionMap() + setStrict(true)
 *   in any consumer that needs flexible queries.
 * - No Room — gives full control over projections and row predicates.
 * - Stores only non-sensitive metadata; credentials and tokens live in
 *   AndroidKeyStore-backed EncryptedSharedPreferences, not here.
 */
public class AppDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "app_data.db";
    private static final int DATABASE_VERSION = 1;

    // Table
    static final String TABLE_USERS = "users";

    // Columns (whitelist — no PII beyond these)
    static final String COL_ID           = "id";
    static final String COL_USERNAME     = "username";
    static final String COL_DISPLAY_NAME = "display_name";
    static final String COL_CREATED_AT   = "created_at";
    static final String COL_LAST_LOGIN_AT = "last_login_at";

    private static final String CREATE_USERS =
            "CREATE TABLE " + TABLE_USERS + " ("
                    + COL_ID            + " TEXT PRIMARY KEY NOT NULL, "
                    + COL_USERNAME      + " TEXT NOT NULL UNIQUE, "
                    + COL_DISPLAY_NAME  + " TEXT NOT NULL, "
                    + COL_CREATED_AT    + " INTEGER NOT NULL, "
                    + COL_LAST_LOGIN_AT + " INTEGER NOT NULL"
                    + ")";

    private static AppDatabase instance;
    private UserDao userDao;

    private AppDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabase(context.getApplicationContext());
        }
        return instance;
    }

    public synchronized UserDao userDao() {
        if (userDao == null) {
            userDao = new UserDao(getWritableDatabase());
        }
        return userDao;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USERS);
        Logger.debug("Database created with users table");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 — no migrations yet
        Logger.debug("Database upgrade: " + oldVersion + " → " + newVersion);
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Not supported — wipe and recreate
        Logger.warn("Database downgrade requested — dropping tables");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }
}

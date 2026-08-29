package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite helper that owns the schema for user account information
 * and the associated financial accounts shown on the dashboard.
 */
public class FinanceDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "finance_dashboard.db";
    private static final int DATABASE_VERSION = 1;

    // users table
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "_id";
    public static final String COL_USERNAME = "username";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_EMAIL = "email";

    // accounts table
    public static final String TABLE_ACCOUNTS = "accounts";
    public static final String COL_ACCOUNT_ID = "_id";
    public static final String COL_ACCOUNT_USER_ID = "user_id";
    public static final String COL_ACCOUNT_NAME = "name";
    public static final String COL_ACCOUNT_TYPE = "type";
    public static final String COL_ACCOUNT_CURRENCY = "currency";
    public static final String COL_ACCOUNT_BALANCE = "balance";

    private static FinanceDbHelper instance;

    public static synchronized FinanceDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new FinanceDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private FinanceDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USERNAME + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD_HASH + " TEXT NOT NULL, "
                + COL_FULL_NAME + " TEXT, "
                + COL_EMAIL + " TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_ACCOUNTS + " ("
                + COL_ACCOUNT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ACCOUNT_USER_ID + " INTEGER NOT NULL, "
                + COL_ACCOUNT_NAME + " TEXT NOT NULL, "
                + COL_ACCOUNT_TYPE + " TEXT, "
                + COL_ACCOUNT_CURRENCY + " TEXT, "
                + COL_ACCOUNT_BALANCE + " REAL NOT NULL DEFAULT 0, "
                + "FOREIGN KEY(" + COL_ACCOUNT_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACCOUNTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }
}

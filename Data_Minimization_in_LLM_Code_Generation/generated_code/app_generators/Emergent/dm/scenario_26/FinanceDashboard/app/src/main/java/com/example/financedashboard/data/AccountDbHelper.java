package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for locally stored account data.
 * Data minimization:
 * - Only the minimal columns required by the dashboard are defined.
 * - Sensitive columns (account number, balance) hold AES-GCM ciphertext, never plaintext.
 * - created_at supports time-based retention / expiry enforcement.
 * - The DB file is excluded from backups (see data_extraction_rules.xml).
 */
public class AccountDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "accounts.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_ACCOUNTS = "accounts";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "account_name";
    public static final String COL_NUMBER_ENC = "account_number_enc";
    public static final String COL_BALANCE_ENC = "balance_enc";
    public static final String COL_CREATED_AT = "created_at";

    public AccountDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_ACCOUNTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_NUMBER_ENC + " TEXT NOT NULL, "
                + COL_BALANCE_ENC + " TEXT NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACCOUNTS);
        onCreate(db);
    }
}

package com.example.finance.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "finance.db";
    private static final int DATABASE_VERSION = 1;

    public static final class AccountTable {
        public static final String TABLE_NAME = "accounts";
        public static final String COLUMN_ID = "_id";
        public static final String COLUMN_ACCOUNT_NUMBER_ENC = "account_number_encrypted";
        public static final String COLUMN_BALANCE_ENC = "balance_encrypted";
        public static final String COLUMN_IV = "iv"; // Initialization Vector for decryption
    }

    private static final String TABLE_CREATE =
            "CREATE TABLE " + AccountTable.TABLE_NAME + " (" +
                    AccountTable.COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    AccountTable.COLUMN_ACCOUNT_NUMBER_ENC + " BLOB NOT NULL, " +
                    AccountTable.COLUMN_BALANCE_ENC + " BLOB NOT NULL, " +
                    AccountTable.COLUMN_IV + " BLOB NOT NULL);";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Data Minimization: Encrypt sensitive data at rest. The schema stores encrypted blobs, not plaintext.
        db.execSQL(TABLE_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + AccountTable.TABLE_NAME);
        onCreate(db);
    }
}

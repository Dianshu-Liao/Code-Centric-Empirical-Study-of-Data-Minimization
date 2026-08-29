package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class FinanceDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "finance_dashboard.db";
    private static final int DB_VERSION = 1;

    public FinanceDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createAccounts = "CREATE TABLE " + FinanceContract.Accounts.TABLE_NAME + " ("
                + FinanceContract.Accounts._ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + FinanceContract.Accounts.COLUMN_NAME + " TEXT NOT NULL,"
                + FinanceContract.Accounts.COLUMN_TYPE + " TEXT NOT NULL,"
                + FinanceContract.Accounts.COLUMN_BALANCE_CENTS + " INTEGER NOT NULL,"
                + FinanceContract.Accounts.COLUMN_ACCOUNT_NUMBER_ENCRYPTED + " TEXT NOT NULL,"
                + FinanceContract.Accounts.COLUMN_UPDATED_AT_MS + " INTEGER NOT NULL"
                + ")";
        db.execSQL(createAccounts);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + FinanceContract.Accounts.TABLE_NAME);
        onCreate(db);
    }
}

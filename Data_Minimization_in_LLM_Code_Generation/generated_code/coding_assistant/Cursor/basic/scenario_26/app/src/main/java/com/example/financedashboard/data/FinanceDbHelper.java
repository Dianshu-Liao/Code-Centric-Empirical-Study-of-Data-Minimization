package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class FinanceDbHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "finance_dashboard.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_ACCOUNT = "accounts";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "name";
    public static final String COL_TYPE = "type";
    public static final String COL_BALANCE = "balance";
    public static final String COL_CURRENCY = "currency";
    public static final String COL_OWNER = "owner";

    public FinanceDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createAccountTable = "CREATE TABLE " + TABLE_ACCOUNT + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_TYPE + " TEXT NOT NULL, "
                + COL_BALANCE + " REAL NOT NULL, "
                + COL_CURRENCY + " TEXT NOT NULL, "
                + COL_OWNER + " TEXT NOT NULL"
                + ")";
        db.execSQL(createAccountTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACCOUNT);
        onCreate(db);
    }
}

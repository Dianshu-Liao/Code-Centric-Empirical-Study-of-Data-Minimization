package com.example.receiptscanner.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class ExpenseDbHelper extends SQLiteOpenHelper {
    public static final int DATABASE_VERSION = 1;
    public static final String DATABASE_NAME = "expenses.db";

    private static final String SQL_CREATE_ENTRIES =
            "CREATE TABLE " + ExpenseContract.ExpenseEntry.TABLE_NAME + " (" +
                    ExpenseContract.ExpenseEntry._ID + " INTEGER PRIMARY KEY," +
                    ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE + " TEXT," +
                    ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT + " REAL," +
                    ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE + " INTEGER," +
                    ExpenseContract.ExpenseEntry.COLUMN_NAME_IMAGE_URI + " TEXT)";

    private static final String SQL_DELETE_ENTRIES =
            "DROP TABLE IF EXISTS " + ExpenseContract.ExpenseEntry.TABLE_NAME;

    public ExpenseDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ENTRIES);
    }

    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // This database is only a cache for online data, so its upgrade policy is
        // to simply to discard the data and start over
        db.execSQL(SQL_DELETE_ENTRIES);
        onCreate(db);
    }

    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onUpgrade(db, oldVersion, newVersion);
    }
}

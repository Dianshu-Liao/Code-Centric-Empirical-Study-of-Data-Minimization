package com.example.receiptscanner;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class ExpenseDatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "expense_records.db";
    private static final int DATABASE_VERSION = 1;

    public ExpenseDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + ExpenseContract.Expenses.TABLE_NAME + " ("
                + ExpenseContract.Expenses._ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + ExpenseContract.Expenses.COL_MERCHANT + " TEXT NOT NULL,"
                + ExpenseContract.Expenses.COL_AMOUNT_CENTS + " INTEGER NOT NULL CHECK(" + ExpenseContract.Expenses.COL_AMOUNT_CENTS + " >= 0),"
                + ExpenseContract.Expenses.COL_CURRENCY_CODE + " TEXT NOT NULL,"
                + ExpenseContract.Expenses.COL_EXPENSE_DATE + " TEXT NOT NULL,"
                + ExpenseContract.Expenses.COL_CATEGORY + " TEXT NOT NULL,"
                + ExpenseContract.Expenses.COL_CREATED_AT + " INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_expenses_created_at ON "
                + ExpenseContract.Expenses.TABLE_NAME
                + "(" + ExpenseContract.Expenses.COL_CREATED_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ExpenseContract.Expenses.TABLE_NAME);
        onCreate(db);
    }
}

package com.example.receiptexpense;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class ExpenseDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "expenses.db";
    private static final int DB_VERSION = 1;

    public ExpenseDbHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + ExpenseContract.ExpenseEntry.TABLE + " (" +
                        ExpenseContract.ExpenseEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        ExpenseContract.ExpenseEntry.COL_CREATED_AT + " INTEGER NOT NULL, " +
                        ExpenseContract.ExpenseEntry.COL_MERCHANT + " TEXT NOT NULL, " +
                        ExpenseContract.ExpenseEntry.COL_AMOUNT_CENTS + " INTEGER NOT NULL, " +
                        ExpenseContract.ExpenseEntry.COL_RECEIPT_PATH + " TEXT NOT NULL" +
                        ")"
        );
        db.execSQL("CREATE INDEX idx_expenses_created_at ON " +
                ExpenseContract.ExpenseEntry.TABLE + "(" + ExpenseContract.ExpenseEntry.COL_CREATED_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No-op for v1
    }

    public Cursor queryExpenses(
            String[] projection,
            @Nullable String selection,
            @Nullable String[] selectionArgs,
            @Nullable String orderBy,
            @Nullable String limit
    ) {
        // Explicit projection required by callers; no "SELECT *".
        return getReadableDatabase().query(
                ExpenseContract.ExpenseEntry.TABLE,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                orderBy,
                limit
        );
    }
}

package com.example.receiptscanner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseRepository {
    private final ExpenseDatabaseHelper dbHelper;

    public ExpenseRepository(Context context) {
        this.dbHelper = new ExpenseDatabaseHelper(context);
    }

    public long insertExpense(String merchant, long amountCents, String currencyCode, String expenseDate, String category) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ExpenseContract.Expenses.COL_MERCHANT, merchant);
        values.put(ExpenseContract.Expenses.COL_AMOUNT_CENTS, amountCents);
        values.put(ExpenseContract.Expenses.COL_CURRENCY_CODE, currencyCode.toUpperCase(Locale.US));
        values.put(ExpenseContract.Expenses.COL_EXPENSE_DATE, expenseDate);
        values.put(ExpenseContract.Expenses.COL_CATEGORY, category);
        values.put(ExpenseContract.Expenses.COL_CREATED_AT, System.currentTimeMillis());
        return db.insertOrThrow(ExpenseContract.Expenses.TABLE_NAME, null, values);
    }

    public List<Expense> listRecentExpenses(int limit, long minCreatedAtInclusive) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(ExpenseContract.Expenses.TABLE_NAME);
        queryBuilder.setProjectionMap(ExpenseContract.Expenses.PROJECTION_MAP);
        queryBuilder.setStrict(true);

        String selection = ExpenseContract.Expenses.COL_CREATED_AT + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(minCreatedAtInclusive)};
        String sortOrder = ExpenseContract.Expenses.COL_CREATED_AT + " DESC";

        Cursor cursor = queryBuilder.query(
                db,
                ExpenseContract.Expenses.PROJECTION_LIST,
                selection,
                selectionArgs,
                null,
                null,
                sortOrder,
                String.valueOf(Math.max(1, limit))
        );

        List<Expense> expenses = new ArrayList<>();
        try {
            int idxId = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses._ID);
            int idxMerchant = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_MERCHANT);
            int idxAmountCents = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_AMOUNT_CENTS);
            int idxCurrency = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_CURRENCY_CODE);
            int idxDate = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_EXPENSE_DATE);
            int idxCategory = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_CATEGORY);
            int idxCreatedAt = cursor.getColumnIndexOrThrow(ExpenseContract.Expenses.COL_CREATED_AT);

            while (cursor.moveToNext()) {
                expenses.add(new Expense(
                        cursor.getLong(idxId),
                        cursor.getString(idxMerchant),
                        cursor.getLong(idxAmountCents),
                        cursor.getString(idxCurrency),
                        cursor.getString(idxDate),
                        cursor.getString(idxCategory),
                        cursor.getLong(idxCreatedAt)
                ));
            }
        } finally {
            cursor.close();
        }

        return expenses;
    }

    public int deleteExpiredExpenses(long expiryTimestampExclusive) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String whereClause = ExpenseContract.Expenses.COL_CREATED_AT + " < ?";
        String[] whereArgs = new String[]{String.valueOf(expiryTimestampExclusive)};
        return db.delete(ExpenseContract.Expenses.TABLE_NAME, whereClause, whereArgs);
    }

    public void close() {
        dbHelper.close();
    }
}

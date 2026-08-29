package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.financedashboard.model.Account;

import java.util.ArrayList;
import java.util.List;

public class AccountRepository {
    private final FinanceDbHelper dbHelper;

    public AccountRepository(Context context) {
        this.dbHelper = new FinanceDbHelper(context.getApplicationContext());
    }

    public long addAccount(String owner, Account account) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(FinanceDbHelper.COL_NAME, account.getName());
        values.put(FinanceDbHelper.COL_TYPE, account.getType());
        values.put(FinanceDbHelper.COL_BALANCE, account.getBalance());
        values.put(FinanceDbHelper.COL_CURRENCY, account.getCurrency());
        values.put(FinanceDbHelper.COL_OWNER, owner);
        return db.insert(FinanceDbHelper.TABLE_ACCOUNT, null, values);
    }

    public List<Account> getAccountsByOwner(String owner) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Account> result = new ArrayList<>();

        String[] columns = {
                FinanceDbHelper.COL_ID,
                FinanceDbHelper.COL_NAME,
                FinanceDbHelper.COL_TYPE,
                FinanceDbHelper.COL_BALANCE,
                FinanceDbHelper.COL_CURRENCY
        };
        String selection = FinanceDbHelper.COL_OWNER + " = ?";
        String[] args = {owner};

        Cursor cursor = db.query(
                FinanceDbHelper.TABLE_ACCOUNT,
                columns,
                selection,
                args,
                null,
                null,
                FinanceDbHelper.COL_ID + " DESC"
        );

        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_NAME));
                String type = cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_TYPE));
                double balance = cursor.getDouble(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_BALANCE));
                String currency = cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_CURRENCY));
                result.add(new Account(id, name, type, balance, currency));
            }
        } finally {
            cursor.close();
        }

        return result;
    }

    public double getTotalBalanceByOwner(String owner) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + FinanceDbHelper.COL_BALANCE + ") FROM " + FinanceDbHelper.TABLE_ACCOUNT
                        + " WHERE " + FinanceDbHelper.COL_OWNER + " = ?",
                new String[]{owner}
        );

        try {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getDouble(0);
            }
            return 0.0;
        } finally {
            cursor.close();
        }
    }

    public int deleteAccount(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String where = FinanceDbHelper.COL_ID + " = ?";
        String[] args = {String.valueOf(id)};
        return db.delete(FinanceDbHelper.TABLE_ACCOUNT, where, args);
    }
}

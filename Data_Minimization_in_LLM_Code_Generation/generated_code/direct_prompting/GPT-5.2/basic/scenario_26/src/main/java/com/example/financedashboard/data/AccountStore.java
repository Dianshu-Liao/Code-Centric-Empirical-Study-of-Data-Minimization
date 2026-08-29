package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class AccountStore {

    private final DbHelper dbHelper;

    public AccountStore(Context context) {
        this.dbHelper = new DbHelper(context.getApplicationContext());
    }

    public void save(Account account) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Accounts.COL_ACCOUNT_ID, account.getAccountId());
        cv.put(DbContract.Accounts.COL_NAME, account.getName());
        cv.put(DbContract.Accounts.COL_EMAIL, account.getEmail());
        cv.put(DbContract.Accounts.COL_CURRENCY, account.getCurrency());

        db.insertWithOnConflict(
                DbContract.Accounts.TABLE,
                null,
                cv,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    public Account get(String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) return null;

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] cols = {
                DbContract.Accounts.COL_ACCOUNT_ID,
                DbContract.Accounts.COL_NAME,
                DbContract.Accounts.COL_EMAIL,
                DbContract.Accounts.COL_CURRENCY
        };

        try (Cursor c = db.query(
                DbContract.Accounts.TABLE,
                cols,
                DbContract.Accounts.COL_ACCOUNT_ID + "=?",
                new String[]{accountId},
                null, null, null
        )) {
            if (c.moveToFirst()) {
                return new Account(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3)
                );
            }
        }
        return null;
    }

    public List<Account> getAll() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Account> out = new ArrayList<>();

        String[] cols = {
                DbContract.Accounts.COL_ACCOUNT_ID,
                DbContract.Accounts.COL_NAME,
                DbContract.Accounts.COL_EMAIL,
                DbContract.Accounts.COL_CURRENCY
        };

        try (Cursor c = db.query(
                DbContract.Accounts.TABLE,
                cols,
                null,
                null,
                null, null,
                DbContract.Accounts.COL_ACCOUNT_ID + " ASC"
        )) {
            while (c.moveToNext()) {
                out.add(new Account(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3)
                ));
            }
        }
        return out;
    }

    public void delete(String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                DbContract.Accounts.TABLE,
                DbContract.Accounts.COL_ACCOUNT_ID + "=?",
                new String[]{accountId}
        );
    }
}

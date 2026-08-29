package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

public final class AccountRepository {

    private final AppDbHelper dbHelper;

    // Column whitelist (data minimization)
    private static final String[] PROJECTION = new String[] {
            DbContract.Accounts._ID,
            DbContract.Accounts.COL_DISPLAY_NAME,
            DbContract.Accounts.COL_ACCOUNT_ALIAS
    };

    public AccountRepository(@NonNull Context context) {
        this.dbHelper = new AppDbHelper(context.getApplicationContext());
    }

    public long upsertSingleAccount(@NonNull Account account) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Keep only one account row: delete all then insert.
            db.delete(DbContract.Accounts.TABLE, null, null);

            ContentValues cv = new ContentValues();
            cv.put(DbContract.Accounts.COL_DISPLAY_NAME, account.displayName);
            cv.put(DbContract.Accounts.COL_ACCOUNT_ALIAS, account.accountAlias);

            long id = db.insertOrThrow(DbContract.Accounts.TABLE, null, cv);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public List<Account> getAccountsLimited(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 5)); // hard bound
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Explicit projection + LIMIT to bound result size.
        Cursor c = db.query(
                DbContract.Accounts.TABLE,
                PROJECTION,
                null,
                null,
                null,
                null,
                DbContract.Accounts._ID + " DESC",
                String.valueOf(safeLimit)
        );

        List<Account> out = new ArrayList<>();
        try {
            int idxId = c.getColumnIndexOrThrow(DbContract.Accounts._ID);
            int idxName = c.getColumnIndexOrThrow(DbContract.Accounts.COL_DISPLAY_NAME);
            int idxAlias = c.getColumnIndexOrThrow(DbContract.Accounts.COL_ACCOUNT_ALIAS);

            while (c.moveToNext()) {
                out.add(new Account(
                        c.getLong(idxId),
                        c.getString(idxName),
                        c.getString(idxAlias)
                ));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public void purgeExpiredOrOrphanedData() {
        // Placeholder for retention policy expansion; no-op for accounts in this minimal app.
    }
}

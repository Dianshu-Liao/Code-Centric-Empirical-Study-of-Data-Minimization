package com.financedashboard.model;

import android.database.Cursor;

import com.financedashboard.data.FinanceContract.AccountEntry;

import java.util.Locale;

/**
 * Immutable account model — populated from a Cursor using minimal projection.
 */
public class Account {

    public final long id;
    public final String accountName;
    public final String accountType;
    public final double balance;
    public final String currency;
    public final String institution;
    public final long createdAt;
    public final long updatedAt;

    private Account(long id, String accountName, String accountType,
                    double balance, String currency, String institution,
                    long createdAt, long updatedAt) {
        this.id = id;
        this.accountName = accountName;
        this.accountType = accountType;
        this.balance = balance;
        this.currency = currency;
        this.institution = institution;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Builds an Account from a cursor positioned at a valid row.
     * Only reads the columns present in the projection — no column-index guessing.
     */
    public static Account fromCursor(Cursor cursor) {
        int idIdx = cursor.getColumnIndexOrThrow(AccountEntry.COLUMN_ID);
        int nameIdx = cursor.getColumnIndexOrThrow(AccountEntry.COLUMN_ACCOUNT_NAME);
        int typeIdx = cursor.getColumnIndexOrThrow(AccountEntry.COLUMN_ACCOUNT_TYPE);
        int balIdx = cursor.getColumnIndexOrThrow(AccountEntry.COLUMN_BALANCE);
        int curIdx = cursor.getColumnIndexOrThrow(AccountEntry.COLUMN_CURRENCY);

        long id = cursor.getLong(idIdx);
        String name = cursor.getString(nameIdx);
        String type = cursor.getString(typeIdx);
        double balance = cursor.getDouble(balIdx);
        String currency = cursor.getString(curIdx);

        // Optional columns
        int instIdx = cursor.getColumnIndex(AccountEntry.COLUMN_INSTITUTION);
        String institution = instIdx >= 0 ? cursor.getString(instIdx) : null;

        int caIdx = cursor.getColumnIndex(AccountEntry.COLUMN_CREATED_AT);
        long createdAt = caIdx >= 0 ? cursor.getLong(caIdx) : 0L;

        int uaIdx = cursor.getColumnIndex(AccountEntry.COLUMN_UPDATED_AT);
        long updatedAt = uaIdx >= 0 ? cursor.getLong(uaIdx) : 0L;

        return new Account(id, name, type, balance, currency,
                institution, createdAt, updatedAt);
    }

    public String getFormattedBalance() {
        return String.format(Locale.US, "%.2f %s", balance, currency);
    }
}

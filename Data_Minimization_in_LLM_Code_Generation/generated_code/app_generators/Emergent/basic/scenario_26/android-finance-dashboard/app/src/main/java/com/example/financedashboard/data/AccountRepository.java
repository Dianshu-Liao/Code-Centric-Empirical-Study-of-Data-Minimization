package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.financedashboard.model.Account;
import com.example.financedashboard.model.User;
import com.example.financedashboard.util.PasswordUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Central data access point for storing and retrieving account
 * information. Wraps all SQLite reads/writes behind a simple API.
 */
public class AccountRepository {

    private final FinanceDbHelper dbHelper;

    public AccountRepository(Context context) {
        this.dbHelper = FinanceDbHelper.getInstance(context);
    }

    /* ------------------------- Users ------------------------- */

    /**
     * Creates a new user. Returns the new row id, or -1 if the
     * username already exists / insertion failed.
     */
    public long createUser(String username, String password, String fullName, String email) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(FinanceDbHelper.COL_USERNAME, username);
        values.put(FinanceDbHelper.COL_PASSWORD_HASH, PasswordUtils.hash(password));
        values.put(FinanceDbHelper.COL_FULL_NAME, fullName);
        values.put(FinanceDbHelper.COL_EMAIL, email);
        return db.insert(FinanceDbHelper.TABLE_USERS, null, values);
    }

    /**
     * Validates credentials. Returns the matching {@link User} on
     * success, or null when the credentials are invalid.
     */
    public User authenticate(String username, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                FinanceDbHelper.TABLE_USERS,
                null,
                FinanceDbHelper.COL_USERNAME + " = ?",
                new String[]{username},
                null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            String storedHash = cursor.getString(
                    cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_PASSWORD_HASH));
            if (PasswordUtils.verify(password, storedHash)) {
                user = mapUser(cursor);
            }
        }
        cursor.close();
        return user;
    }

    public User getUserById(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                FinanceDbHelper.TABLE_USERS,
                null,
                FinanceDbHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            user = mapUser(cursor);
        }
        cursor.close();
        return user;
    }

    private User mapUser(Cursor cursor) {
        return new User(
                cursor.getLong(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_USERNAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_FULL_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_EMAIL)));
    }

    /* ----------------------- Accounts ------------------------ */

    public long addAccount(long userId, String name, String type, String currency, double balance) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(FinanceDbHelper.COL_ACCOUNT_USER_ID, userId);
        values.put(FinanceDbHelper.COL_ACCOUNT_NAME, name);
        values.put(FinanceDbHelper.COL_ACCOUNT_TYPE, type);
        values.put(FinanceDbHelper.COL_ACCOUNT_CURRENCY, currency);
        values.put(FinanceDbHelper.COL_ACCOUNT_BALANCE, balance);
        return db.insert(FinanceDbHelper.TABLE_ACCOUNTS, null, values);
    }

    public List<Account> getAccountsForUser(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                FinanceDbHelper.TABLE_ACCOUNTS,
                null,
                FinanceDbHelper.COL_ACCOUNT_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                FinanceDbHelper.COL_ACCOUNT_NAME + " ASC");

        List<Account> accounts = new ArrayList<>();
        while (cursor.moveToNext()) {
            accounts.add(new Account(
                    cursor.getLong(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ACCOUNT_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ACCOUNT_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ACCOUNT_TYPE)),
                    cursor.getString(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ACCOUNT_CURRENCY)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(FinanceDbHelper.COL_ACCOUNT_BALANCE))));
        }
        cursor.close();
        return accounts;
    }

    public double getTotalBalance(long userId) {
        double total = 0d;
        for (Account account : getAccountsForUser(userId)) {
            total += account.getBalance();
        }
        return total;
    }

    /**
     * Seeds a set of demo accounts for a freshly created user so the
     * dashboard is not empty on first login.
     */
    public void seedDemoAccounts(long userId) {
        addAccount(userId, "Everyday Checking", "Checking", "USD", 4820.55);
        addAccount(userId, "High-Yield Savings", "Savings", "USD", 15230.00);
        addAccount(userId, "Brokerage", "Investment", "USD", 8975.42);
        addAccount(userId, "Travel Rewards Card", "Credit", "USD", -1240.18);
    }
}

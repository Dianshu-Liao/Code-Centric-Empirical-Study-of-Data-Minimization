package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.financedashboard.crypto.CryptoManager;
import com.example.financedashboard.data.model.Account;
import com.example.financedashboard.util.SecureLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository for account rows.
 * Data minimization (queries):
 * - Reads use {@link SQLiteQueryBuilder} with a projection map + setStrict(true) to
 *   whitelist columns and reject unauthorized/injected column references.
 * - Every read specifies an explicit projection and a bounded LIMIT (never SELECT *).
 * - Sensitive fields are AES-GCM encrypted before insertion and decrypted only in
 *   memory for display; the account number is additionally masked.
 * Retention:
 * - {@link #purgeExpired()} deletes rows older than the retention window.
 * - {@link #wipeAll()} removes all account data on logout / account deletion.
 */
public class AccountRepository {

    private static final String TAG = "AccountRepository";
    private static final int MAX_ROWS = 100;

    // Retain locally cached account data for at most 30 days.
    private static final long RETENTION_MS = 30L * 24 * 60 * 60 * 1000;

    private final AccountDbHelper dbHelper;
    private final Map<String, String> projectionMap;

    public AccountRepository(Context context) {
        this.dbHelper = new AccountDbHelper(context);
        this.projectionMap = new HashMap<>();
        // Column whitelist: only these columns may be projected.
        projectionMap.put(AccountDbHelper.COL_ID, AccountDbHelper.COL_ID);
        projectionMap.put(AccountDbHelper.COL_NAME, AccountDbHelper.COL_NAME);
        projectionMap.put(AccountDbHelper.COL_NUMBER_ENC, AccountDbHelper.COL_NUMBER_ENC);
        projectionMap.put(AccountDbHelper.COL_BALANCE_ENC, AccountDbHelper.COL_BALANCE_ENC);
    }

    public long addAccount(String name, String accountNumber, String balance) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(AccountDbHelper.COL_NAME, name);
            values.put(AccountDbHelper.COL_NUMBER_ENC, CryptoManager.encrypt(accountNumber));
            values.put(AccountDbHelper.COL_BALANCE_ENC, CryptoManager.encrypt(balance));
            values.put(AccountDbHelper.COL_CREATED_AT, System.currentTimeMillis());
            return db.insert(AccountDbHelper.TABLE_ACCOUNTS, null, values);
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to add account");
            return -1;
        }
    }

    public List<Account> getAccounts() {
        purgeExpired();
        List<Account> accounts = new ArrayList<>();

        // Explicit projection only (no SELECT *).
        String[] projection = {
                AccountDbHelper.COL_ID,
                AccountDbHelper.COL_NAME,
                AccountDbHelper.COL_NUMBER_ENC,
                AccountDbHelper.COL_BALANCE_ENC
        };

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(AccountDbHelper.TABLE_ACCOUNTS);
        qb.setProjectionMap(projectionMap);   // column whitelisting
        qb.setStrict(true);                    // reject unauthorized columns / injection

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = qb.query(
                db,
                projection,
                null,                          // selection
                null,                          // selectionArgs
                null,                          // groupBy
                null,                          // having
                AccountDbHelper.COL_NAME + " ASC",
                String.valueOf(MAX_ROWS))) {   // bounded LIMIT

            while (cursor != null && cursor.moveToNext()) {
                long id = cursor.getLong(
                        cursor.getColumnIndexOrThrow(AccountDbHelper.COL_ID));
                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow(AccountDbHelper.COL_NAME));
                String number = CryptoManager.decrypt(cursor.getString(
                        cursor.getColumnIndexOrThrow(AccountDbHelper.COL_NUMBER_ENC)));
                String balance = CryptoManager.decrypt(cursor.getString(
                        cursor.getColumnIndexOrThrow(AccountDbHelper.COL_BALANCE_ENC)));
                accounts.add(new Account(id, name, mask(number), balance));
            }
        } catch (Exception e) {
            SecureLog.e(TAG, "Failed to read accounts");
        }
        return accounts;
    }

    /** Time-based retention: delete rows older than the retention window. */
    public void purgeExpired() {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            long threshold = System.currentTimeMillis() - RETENTION_MS;
            db.delete(AccountDbHelper.TABLE_ACCOUNTS,
                    AccountDbHelper.COL_CREATED_AT + " < ?",
                    new String[]{ String.valueOf(threshold) });
        } catch (Exception e) {
            SecureLog.e(TAG, "Retention purge failed");
        }
    }

    /** Wipe all locally stored account data (logout / account deletion). */
    public void wipeAll() {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.delete(AccountDbHelper.TABLE_ACCOUNTS, null, null);
        } catch (Exception e) {
            SecureLog.e(TAG, "Wipe failed");
        }
    }

    /** Show only the last 4 digits; never surface full account numbers. */
    private String mask(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        return "**** **** " + accountNumber.substring(accountNumber.length() - 4);
    }
}

package com.example.financedashboard.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.example.financedashboard.model.Account;
import com.example.financedashboard.security.CryptoManager;

import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;

public class AccountRepository {

    private final ContentResolver resolver;
    private final CryptoManager cryptoManager;

    public AccountRepository(Context context, CryptoManager cryptoManager) {
        this.resolver = context.getContentResolver();
        this.cryptoManager = cryptoManager;
    }

    public void saveAccount(String name, String type, long balanceCents, String accountNumberRaw)
            throws GeneralSecurityException {
        String encryptedAccountNumber = cryptoManager.encryptForAccount(accountNumberRaw);

        ContentValues values = new ContentValues();
        values.put(FinanceContract.Accounts.COLUMN_NAME, name);
        values.put(FinanceContract.Accounts.COLUMN_TYPE, type);
        values.put(FinanceContract.Accounts.COLUMN_BALANCE_CENTS, balanceCents);
        values.put(FinanceContract.Accounts.COLUMN_ACCOUNT_NUMBER_ENCRYPTED, encryptedAccountNumber);
        values.put(FinanceContract.Accounts.COLUMN_UPDATED_AT_MS, System.currentTimeMillis());
        resolver.insert(FinanceContract.Accounts.CONTENT_URI, values);
    }

    public List<Account> listRecentAccounts(int maxRows) {
        List<Account> result = new ArrayList<>();

        Uri queryUri = FinanceContract.Accounts.CONTENT_URI
                .buildUpon()
                .appendQueryParameter("limit", String.valueOf(Math.max(1, maxRows)))
                .build();

        String[] projection = new String[]{
                FinanceContract.Accounts._ID,
                FinanceContract.Accounts.COLUMN_NAME,
                FinanceContract.Accounts.COLUMN_TYPE,
                FinanceContract.Accounts.COLUMN_BALANCE_CENTS,
                FinanceContract.Accounts.COLUMN_UPDATED_AT_MS
        };

        String selection = FinanceContract.Accounts.COLUMN_UPDATED_AT_MS + " > ?";
        String[] selectionArgs = new String[]{String.valueOf(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000)};
        String orderBy = FinanceContract.Accounts.COLUMN_UPDATED_AT_MS + " DESC";

        try (Cursor cursor = resolver.query(queryUri, projection, selection, selectionArgs, orderBy)) {
            if (cursor == null) {
                return result;
            }

            int idCol = cursor.getColumnIndexOrThrow(FinanceContract.Accounts._ID);
            int nameCol = cursor.getColumnIndexOrThrow(FinanceContract.Accounts.COLUMN_NAME);
            int typeCol = cursor.getColumnIndexOrThrow(FinanceContract.Accounts.COLUMN_TYPE);
            int balanceCol = cursor.getColumnIndexOrThrow(FinanceContract.Accounts.COLUMN_BALANCE_CENTS);

            while (cursor.moveToNext()) {
                result.add(new Account(
                        cursor.getLong(idCol),
                        cursor.getString(nameCol),
                        cursor.getString(typeCol),
                        cursor.getLong(balanceCol)
                ));
            }
        }

        return result;
    }

    public void removeAllAccounts() {
        resolver.delete(FinanceContract.Accounts.CONTENT_URI, null, null);
    }
}

package com.example.finance.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.finance.BuildConfig;
import com.example.finance.model.Account;
import com.example.finance.security.EncryptionPayload;
import com.example.finance.security.SecurityManager;

public class AccountRepository {
    private static final String TAG = "AccountRepository";
    private final DatabaseHelper dbHelper;
    private final SecurityManager securityManager;

    public AccountRepository(Context context) {
        this.dbHelper = new DatabaseHelper(context);
        this.securityManager = new SecurityManager();
    }

    public void saveAccount(Account account) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Data Minimization: Transmit only data strictly required. Here we encrypt and store
            // only the necessary account fields.
            String dataToEncrypt = account.getAccountNumber() + ":" + account.getBalance();
            EncryptionPayload payload = securityManager.encryptData(dataToEncrypt);

            if (payload != null) {
                ContentValues values = new ContentValues();
                // We are storing a single encrypted blob for simplicity.
                // A real app might encrypt fields separately if they need to be queried.
                values.put(DatabaseHelper.AccountTable.COLUMN_ACCOUNT_NUMBER_ENC, payload.getCiphertext());
                values.put(DatabaseHelper.AccountTable.COLUMN_BALANCE_ENC, payload.getCiphertext()); // Re-using for demo
                values.put(DatabaseHelper.AccountTable.COLUMN_IV, payload.getIv());

                // For this demo, we replace any existing account.
                db.delete(DatabaseHelper.AccountTable.TABLE_NAME, null, null);
                db.insert(DatabaseHelper.AccountTable.TABLE_NAME, null, values);
                db.setTransactionSuccessful();
            }
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    public void getAccountDetails(SecurityManager.BiometricAuthCallback callback) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        // Data Minimization: Explicitly specify required columns and apply row-level predicates.
        // Avoid retrieving entire tables. Here we limit to 1 row.
        String[] projection = {
                DatabaseHelper.AccountTable.COLUMN_ACCOUNT_NUMBER_ENC,
                DatabaseHelper.AccountTable.COLUMN_IV
        };

        Cursor cursor = db.query(
                DatabaseHelper.AccountTable.TABLE_NAME,
                projection,
                null, // No selection, as we assume only one account for this demo
                null,
                null,
                null,
                null,
                "1" // LIMIT 1
        );

        if (cursor != null && cursor.moveToFirst()) {
            byte[] encryptedData = cursor.getBlob(cursor.getColumnIndexOrThrow(DatabaseHelper.AccountTable.COLUMN_ACCOUNT_NUMBER_ENC));
            byte[] iv = cursor.getBlob(cursor.getColumnIndexOrThrow(DatabaseHelper.AccountTable.COLUMN_IV));
            cursor.close();

            EncryptionPayload payload = new EncryptionPayload(encryptedData, iv);
            // The actual decryption is tied to a user-initiated feature and biometric auth.
            securityManager.showBiometricPromptForDecryption((androidx.appcompat.app.AppCompatActivity) callback, payload, new SecurityManager.BiometricAuthCallback() {
                @Override
                public void onAuthSuccess(String decryptedData) {
                    callback.onAuthSuccess(decryptedData);
                }

                @Override
                public void onAuthError(String error) {
                    callback.onAuthError(error);
                }
            });
        } else {
            if (cursor != null) cursor.close();
            callback.onAuthError("No account data found.");
        }
        db.close();
    }

    public void deleteAllAccounts() {
        // Data Minimization: Implement time-based expiry or cleanup on logout.
        // This method is called on logout to remove all sensitive user data.
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.AccountTable.TABLE_NAME, null, null);
        db.close();
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "All account data has been deleted.");
        }
    }
}

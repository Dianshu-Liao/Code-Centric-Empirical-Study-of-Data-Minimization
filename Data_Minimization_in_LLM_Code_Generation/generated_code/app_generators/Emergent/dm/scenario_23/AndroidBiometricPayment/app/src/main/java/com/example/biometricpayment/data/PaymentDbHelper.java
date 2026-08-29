package com.example.biometricpayment.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for locally recorded, encrypted-at-rest payment records.
 *
 * DATA MINIMIZATION:
 *  - The table stores only feature-required columns.
 *  - The authorization payload column holds AES-GCM ciphertext ONLY; keys are
 *    in AndroidKeyStore, never in this DB.
 *  - created_at supports time-based expiry / retention enforcement.
 */
public final class PaymentDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "payments.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_PAYMENTS = "payments";
    public static final String COL_ID = "_id";
    public static final String COL_MERCHANT = "merchant";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_CIPHERTEXT = "auth_payload";   // AES-GCM blob
    public static final String COL_CREATED_AT = "created_at";     // epoch millis

    public PaymentDbHelper(Context context) {
        // Store strictly inside app-private storage.
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PAYMENTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MERCHANT + " TEXT NOT NULL, "
                + COL_AMOUNT + " TEXT NOT NULL, "
                + COL_CIPHERTEXT + " BLOB NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PAYMENTS);
        onCreate(db);
    }
}

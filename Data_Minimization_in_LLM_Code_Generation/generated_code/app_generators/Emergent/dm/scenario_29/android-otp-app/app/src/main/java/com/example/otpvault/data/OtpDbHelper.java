package com.example.otpvault.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.otpvault.data.OtpContract.OtpEntryTable;

/** Creates and manages the encrypted-payload SQLite store. */
public final class OtpDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "otp_vault.db";
    private static final int DATABASE_VERSION = 1;

    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + OtpEntryTable.TABLE_NAME + " (" +
                    OtpEntryTable._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    OtpEntryTable.COLUMN_LABEL + " TEXT NOT NULL, " +
                    OtpEntryTable.COLUMN_IV + " TEXT NOT NULL, " +
                    OtpEntryTable.COLUMN_CIPHERTEXT + " TEXT NOT NULL, " +
                    OtpEntryTable.COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                    OtpEntryTable.COLUMN_EXPIRES_AT + " INTEGER NOT NULL)";

    public OtpDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // OTP codes are ephemeral; a schema change can safely drop old rows.
        db.execSQL("DROP TABLE IF EXISTS " + OtpEntryTable.TABLE_NAME);
        onCreate(db);
    }
}

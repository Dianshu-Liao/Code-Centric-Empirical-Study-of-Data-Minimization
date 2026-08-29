package com.example.otpvault;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class OtpDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "otp_vault.db";
    private static final int DB_VERSION = 1;

    OtpDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + OtpContract.OtpEntry.TABLE + " (" +
                        OtpContract.OtpEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                        OtpContract.OtpEntry.COL_LABEL + " TEXT," +
                        OtpContract.OtpEntry.COL_CODE_ENC + " BLOB NOT NULL," +
                        OtpContract.OtpEntry.COL_CREATED_AT + " INTEGER NOT NULL," +
                        OtpContract.OtpEntry.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL(
                "CREATE INDEX idx_expires_at ON " + OtpContract.OtpEntry.TABLE +
                        "(" + OtpContract.OtpEntry.COL_EXPIRES_AT + ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No-op for v1.
    }
}

package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

public final class AppDbHelper extends SQLiteOpenHelper {

    public AppDbHelper(@NonNull Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + DbContract.Accounts.TABLE + " (" +
                        DbContract.Accounts._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Accounts.COL_DISPLAY_NAME + " TEXT NOT NULL, " +
                        DbContract.Accounts.COL_ACCOUNT_ALIAS + " TEXT NOT NULL" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE " + DbContract.Sessions.TABLE + " (" +
                        DbContract.Sessions._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Sessions.COL_TOKEN_ENC + " BLOB NOT NULL, " +
                        DbContract.Sessions.COL_TOKEN_IV + " BLOB NOT NULL, " +
                        DbContract.Sessions.COL_CREATED_AT + " INTEGER NOT NULL, " +
                        DbContract.Sessions.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );

        // Data minimization: keep at most one account row and one active session row by policy.
        db.execSQL("CREATE UNIQUE INDEX idx_single_account ON " + DbContract.Accounts.TABLE + " (" + DbContract.Accounts._ID + ")");
        db.execSQL("CREATE INDEX idx_sessions_exp ON " + DbContract.Sessions.TABLE + " (" + DbContract.Sessions.COL_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Minimal schema; destructive migration for sample.
        db.execSQL("DROP TABLE IF EXISTS " + DbContract.Sessions.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + DbContract.Accounts.TABLE);
        onCreate(db);
    }
}

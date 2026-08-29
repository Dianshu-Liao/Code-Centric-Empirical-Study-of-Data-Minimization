package com.example.financedashboard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + DbContract.Accounts.TABLE + " (" +
                        DbContract.Accounts._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Accounts.COL_ACCOUNT_ID + " TEXT NOT NULL UNIQUE, " +
                        DbContract.Accounts.COL_NAME + " TEXT, " +
                        DbContract.Accounts.COL_EMAIL + " TEXT, " +
                        DbContract.Accounts.COL_CURRENCY + " TEXT" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE " + DbContract.Sessions.TABLE + " (" +
                        DbContract.Sessions._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        DbContract.Sessions.COL_TOKEN + " TEXT NOT NULL UNIQUE, " +
                        DbContract.Sessions.COL_DEVICE_NAME + " TEXT, " +
                        DbContract.Sessions.COL_CREATED_AT + " INTEGER NOT NULL, " +
                        DbContract.Sessions.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );

        db.execSQL("CREATE INDEX idx_accounts_account_id ON " + DbContract.Accounts.TABLE +
                "(" + DbContract.Accounts.COL_ACCOUNT_ID + ")");
        db.execSQL("CREATE INDEX idx_sessions_token ON " + DbContract.Sessions.TABLE +
                "(" + DbContract.Sessions.COL_TOKEN + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + DbContract.Accounts.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + DbContract.Sessions.TABLE);
        onCreate(db);
    }
}

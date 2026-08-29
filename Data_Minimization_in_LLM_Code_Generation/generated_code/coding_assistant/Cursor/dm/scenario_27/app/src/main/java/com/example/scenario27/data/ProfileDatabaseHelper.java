package com.example.scenario27.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class ProfileDatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "profile.db";
    private static final int DATABASE_VERSION = 1;

    public ProfileDatabaseHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + ProfileContract.ProfileEntry.TABLE_NAME + " ("
                + ProfileContract.ProfileEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ProfileContract.ProfileEntry.COLUMN_USER_ID + " TEXT NOT NULL UNIQUE, "
                + ProfileContract.ProfileEntry.COLUMN_NAME + " TEXT NOT NULL, "
                + ProfileContract.ProfileEntry.COLUMN_EMAIL + " TEXT NOT NULL, "
                + ProfileContract.ProfileEntry.COLUMN_UPDATED_AT + " INTEGER NOT NULL"
                + ");");
        db.execSQL("CREATE INDEX idx_profile_user_id ON " + ProfileContract.ProfileEntry.TABLE_NAME
                + " (" + ProfileContract.ProfileEntry.COLUMN_USER_ID + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ProfileContract.ProfileEntry.TABLE_NAME);
        onCreate(db);
    }
}

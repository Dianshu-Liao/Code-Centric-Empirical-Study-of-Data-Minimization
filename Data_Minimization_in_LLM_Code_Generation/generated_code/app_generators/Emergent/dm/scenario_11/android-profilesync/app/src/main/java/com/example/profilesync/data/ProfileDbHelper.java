package com.example.profilesync.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

import com.example.profilesync.data.ProfileContract.Profile;

/** SQLiteOpenHelper for the single-table encrypted profile store. */
public final class ProfileDbHelper extends SQLiteOpenHelper {

    static final String DATABASE_NAME = "profile.db";
    private static final int DATABASE_VERSION = 1;

    private static final String SQL_CREATE =
            "CREATE TABLE " + Profile.TABLE + " ("
                    + Profile.COL_ID + " INTEGER PRIMARY KEY, "
                    + Profile.COL_IV + " BLOB NOT NULL, "
                    + Profile.COL_PAYLOAD + " BLOB NOT NULL, "
                    + Profile.COL_UPDATED_AT + " INTEGER NOT NULL, "
                    + Profile.COL_EXPIRES_AT + " INTEGER NOT NULL, "
                    + Profile.COL_SYNCED + " INTEGER NOT NULL DEFAULT 0"
                    + ");";

    public ProfileDbHelper(@NonNull Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + Profile.TABLE);
        onCreate(db);
    }
}

package com.example.secureprofile.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite helper for the profile table. The DB lives in app-private internal
 * storage; PII columns hold AES-GCM ciphertext rather than plaintext.
 */
public final class ProfileDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "secure_profile.db";
    private static final int DB_VERSION = 1;

    public ProfileDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + ProfileContract.Profile.TABLE + " (" +
                        ProfileContract.Profile._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        ProfileContract.Profile.COL_USER_ID + " TEXT NOT NULL UNIQUE, " +
                        ProfileContract.Profile.COL_DISPLAY_NAME + " TEXT, " +
                        ProfileContract.Profile.COL_EMAIL_ENC + " TEXT, " +
                        ProfileContract.Profile.COL_EMAIL_IV + " TEXT, " +
                        ProfileContract.Profile.COL_UPDATED_AT + " INTEGER NOT NULL, " +
                        ProfileContract.Profile.COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ProfileContract.Profile.TABLE);
        onCreate(db);
    }
}

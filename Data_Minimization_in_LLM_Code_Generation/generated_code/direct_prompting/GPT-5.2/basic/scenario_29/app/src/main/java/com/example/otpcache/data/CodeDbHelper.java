package com.example.otpcache.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class CodeDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "otp_cache.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE = "codes";

    public static final String COL_ID = "_id";
    public static final String COL_LABEL = "label";
    public static final String COL_CODE = "code";
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_EXPIRES_AT = "expires_at";

    public CodeDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_LABEL + " TEXT, " +
                        COL_CODE + " TEXT NOT NULL, " +
                        COL_CREATED_AT + " INTEGER NOT NULL, " +
                        COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL("CREATE INDEX idx_expires_at ON " + TABLE + " (" + COL_EXPIRES_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}

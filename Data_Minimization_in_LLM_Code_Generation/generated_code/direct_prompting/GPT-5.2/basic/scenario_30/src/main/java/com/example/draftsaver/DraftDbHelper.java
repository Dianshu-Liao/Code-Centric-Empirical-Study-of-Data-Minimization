package com.example.draftsaver;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DraftDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "drafts.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_DRAFTS = "drafts";
    public static final String COL_ID = "_id";
    public static final String COL_TO = "recipient";
    public static final String COL_MESSAGE = "message";
    public static final String COL_CREATED_AT = "created_at";

    public DraftDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_DRAFTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TO + " TEXT, "
                + COL_MESSAGE + " TEXT, "
                + COL_CREATED_AT + " INTEGER NOT NULL"
                + ")";
        db.execSQL(sql);

        db.execSQL("CREATE INDEX idx_drafts_created_at ON " + TABLE_DRAFTS + " (" + COL_CREATED_AT + " DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRAFTS);
        onCreate(db);
    }
}

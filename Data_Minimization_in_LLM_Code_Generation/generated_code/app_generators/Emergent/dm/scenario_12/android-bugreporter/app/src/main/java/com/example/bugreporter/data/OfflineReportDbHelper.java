package com.example.bugreporter.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite helper for the offline retry queue.
 *
 * <p>The schema is intentionally tiny — only the columns the retry feature
 * actually needs are defined.</p>
 */
final class OfflineReportDbHelper extends SQLiteOpenHelper {

    static final String DB_NAME = "offline_reports.db";
    static final int DB_VERSION = 1;

    static final String TABLE = "pending_reports";
    static final String COL_ID = "_id";
    static final String COL_PAYLOAD = "payload";
    static final String COL_CREATED_AT = "created_at";

    OfflineReportDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PAYLOAD + " TEXT NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}

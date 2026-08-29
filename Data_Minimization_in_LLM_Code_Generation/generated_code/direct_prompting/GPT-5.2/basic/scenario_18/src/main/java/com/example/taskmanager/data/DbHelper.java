package com.example.taskmanager.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + DbContract.Tasks.TABLE + " (" +
                DbContract.Tasks._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                DbContract.Tasks.COL_TITLE + " TEXT NOT NULL, " +
                DbContract.Tasks.COL_NOTES + " TEXT, " +
                DbContract.Tasks.COL_DUE_AT + " INTEGER NOT NULL DEFAULT 0, " +
                DbContract.Tasks.COL_REMIND_AT + " INTEGER NOT NULL DEFAULT 0, " +
                DbContract.Tasks.COL_COMPLETED + " INTEGER NOT NULL DEFAULT 0, " +
                DbContract.Tasks.COL_CREATED_AT + " INTEGER NOT NULL, " +
                DbContract.Tasks.COL_UPDATED_AT + " INTEGER NOT NULL" +
                ");";
        db.execSQL(sql);

        db.execSQL("CREATE INDEX idx_tasks_completed ON " + DbContract.Tasks.TABLE +
                "(" + DbContract.Tasks.COL_COMPLETED + ");");
        db.execSQL("CREATE INDEX idx_tasks_remind_at ON " + DbContract.Tasks.TABLE +
                "(" + DbContract.Tasks.COL_REMIND_AT + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + DbContract.Tasks.TABLE);
        onCreate(db);
    }
}

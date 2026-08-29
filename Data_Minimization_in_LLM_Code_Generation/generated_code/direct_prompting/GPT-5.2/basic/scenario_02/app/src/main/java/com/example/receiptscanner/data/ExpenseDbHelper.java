package com.example.receiptscanner.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class ExpenseDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "expenses.db";
    private static final int DB_VERSION = 1;

    public ExpenseDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + ExpenseContract.ExpenseEntry.TABLE + " (" +
                ExpenseContract.ExpenseEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                ExpenseContract.ExpenseEntry.COL_MERCHANT + " TEXT NOT NULL, " +
                ExpenseContract.ExpenseEntry.COL_AMOUNT + " REAL NOT NULL, " +
                ExpenseContract.ExpenseEntry.COL_DATE_TEXT + " TEXT, " +
                ExpenseContract.ExpenseEntry.COL_RAW_TEXT + " TEXT, " +
                ExpenseContract.ExpenseEntry.COL_CREATED_AT + " INTEGER NOT NULL" +
                ")";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ExpenseContract.ExpenseEntry.TABLE);
        onCreate(db);
    }

    public long insert(Expense e) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(ExpenseContract.ExpenseEntry.COL_MERCHANT, e.merchant);
        cv.put(ExpenseContract.ExpenseEntry.COL_AMOUNT, e.amount);
        cv.put(ExpenseContract.ExpenseEntry.COL_DATE_TEXT, e.dateText);
        cv.put(ExpenseContract.ExpenseEntry.COL_RAW_TEXT, e.rawText);
        cv.put(ExpenseContract.ExpenseEntry.COL_CREATED_AT, System.currentTimeMillis());
        return db.insert(ExpenseContract.ExpenseEntry.TABLE, null, cv);
    }

    public List<Expense> getAll() {
        SQLiteDatabase db = getReadableDatabase();
        List<Expense> out = new ArrayList<>();

        String[] cols = {
                ExpenseContract.ExpenseEntry._ID,
                ExpenseContract.ExpenseEntry.COL_MERCHANT,
                ExpenseContract.ExpenseEntry.COL_AMOUNT,
                ExpenseContract.ExpenseEntry.COL_DATE_TEXT,
                ExpenseContract.ExpenseEntry.COL_RAW_TEXT,
                ExpenseContract.ExpenseEntry.COL_CREATED_AT
        };

        try (Cursor c = db.query(
                ExpenseContract.ExpenseEntry.TABLE,
                cols,
                null,
                null,
                null,
                null,
                ExpenseContract.ExpenseEntry.COL_CREATED_AT + " DESC"
        )) {
            while (c.moveToNext()) {
                Expense e = new Expense();
                e.id = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry._ID));
                e.merchant = c.getString(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_MERCHANT));
                e.amount = c.getDouble(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_AMOUNT));
                e.dateText = c.getString(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_DATE_TEXT));
                e.rawText = c.getString(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_RAW_TEXT));
                e.createdAt = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_CREATED_AT));
                out.add(e);
            }
        }
        return out;
    }

    public void deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(ExpenseContract.ExpenseEntry.TABLE, null, null);
    }
}

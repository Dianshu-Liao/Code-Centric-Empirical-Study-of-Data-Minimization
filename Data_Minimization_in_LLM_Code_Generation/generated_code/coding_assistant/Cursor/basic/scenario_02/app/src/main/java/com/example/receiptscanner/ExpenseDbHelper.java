package com.example.receiptscanner;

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

    public static final String TABLE_EXPENSE = "expenses";
    public static final String COL_ID = "_id";
    public static final String COL_MERCHANT = "merchant";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_DATE = "date_text";
    public static final String COL_NOTE = "note";

    public ExpenseDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createSql = "CREATE TABLE " + TABLE_EXPENSE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MERCHANT + " TEXT NOT NULL, "
                + COL_AMOUNT + " REAL NOT NULL, "
                + COL_DATE + " TEXT NOT NULL, "
                + COL_NOTE + " TEXT"
                + ")";
        db.execSQL(createSql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSE);
        onCreate(db);
    }

    public long insertExpense(ExpenseRecord record) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MERCHANT, record.getMerchant());
        values.put(COL_AMOUNT, record.getAmount());
        values.put(COL_DATE, record.getDateText());
        values.put(COL_NOTE, record.getNote());
        return db.insert(TABLE_EXPENSE, null, values);
    }

    public List<ExpenseRecord> getAllExpenses() {
        List<ExpenseRecord> records = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String orderBy = COL_ID + " DESC";
        try (Cursor cursor = db.query(TABLE_EXPENSE, null, null, null, null, null, orderBy)) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                String merchant = cursor.getString(cursor.getColumnIndexOrThrow(COL_MERCHANT));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT));
                String dateText = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
                String note = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE));
                records.add(new ExpenseRecord(id, merchant, amount, dateText, note));
            }
        }
        return records;
    }
}

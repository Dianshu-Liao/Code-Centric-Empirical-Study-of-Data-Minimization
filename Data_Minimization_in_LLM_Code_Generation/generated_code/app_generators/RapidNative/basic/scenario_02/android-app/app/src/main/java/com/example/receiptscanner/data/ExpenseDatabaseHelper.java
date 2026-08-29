package com.example.receiptscanner.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class ExpenseDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "receipts.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_EXPENSES = "expenses";
    private static final String COL_ID = "id";
    private static final String COL_MERCHANT = "merchant";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_CATEGORY = "category";
    private static final String COL_DATE = "date";
    private static final String COL_NOTES = "notes";
    private static final String COL_RECEIPT_IMAGE_PATH = "receipt_image_path";

    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_EXPENSES + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_MERCHANT + " TEXT NOT NULL, " +
                    COL_AMOUNT + " REAL NOT NULL, " +
                    COL_CATEGORY + " TEXT, " +
                    COL_DATE + " TEXT NOT NULL, " +
                    COL_NOTES + " TEXT, " +
                    COL_RECEIPT_IMAGE_PATH + " TEXT);";

    public ExpenseDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSES);
        onCreate(db);
    }

    public long insertExpense(Expense expense) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MERCHANT, expense.getMerchant());
        values.put(COL_AMOUNT, expense.getAmount());
        values.put(COL_CATEGORY, expense.getCategory());
        values.put(COL_DATE, expense.getDate());
        values.put(COL_NOTES, expense.getNotes());
        values.put(COL_RECEIPT_IMAGE_PATH, expense.getReceiptImagePath());

        long id = db.insert(TABLE_EXPENSES, null, values);
        db.close();
        return id;
    }

    public int updateExpense(Expense expense) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MERCHANT, expense.getMerchant());
        values.put(COL_AMOUNT, expense.getAmount());
        values.put(COL_CATEGORY, expense.getCategory());
        values.put(COL_DATE, expense.getDate());
        values.put(COL_NOTES, expense.getNotes());
        values.put(COL_RECEIPT_IMAGE_PATH, expense.getReceiptImagePath());

        int rows = db.update(TABLE_EXPENSES, values, COL_ID + " = ?",
                new String[]{String.valueOf(expense.getId())});
        db.close();
        return rows;
    }

    public void deleteExpense(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EXPENSES, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
        db.close();
    }

    public Expense getExpense(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null,
                COL_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);

        Expense expense = null;
        if (cursor != null && cursor.moveToFirst()) {
            expense = cursorToExpense(cursor);
            cursor.close();
        }
        db.close();
        return expense;
    }

    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null, null, null, null, null, COL_DATE + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                expenses.add(cursorToExpense(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        db.close();
        return expenses;
    }

    public double getTotalSpent() {
        double total = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_AMOUNT + ") FROM " + TABLE_EXPENSES, null);
        if (cursor != null && cursor.moveToFirst()) {
            total = cursor.getDouble(0);
            cursor.close();
        }
        db.close();
        return total;
    }

    private Expense cursorToExpense(Cursor cursor) {
        return new Expense(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_MERCHANT)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTES)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_RECEIPT_IMAGE_PATH))
        );
    }
}

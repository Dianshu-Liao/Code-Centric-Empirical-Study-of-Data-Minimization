package com.example.receiptscanner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight SQLite helper that stores expense records locally on the device.
 */
public class ExpenseDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "expenses.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_EXPENSES = "expenses";
    private static final String COL_ID = "id";
    private static final String COL_MERCHANT = "merchant";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_DATE = "date";
    private static final String COL_NOTE = "note";
    private static final String COL_IMAGE_PATH = "image_path";
    private static final String COL_CREATED_AT = "created_at";

    public ExpenseDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_EXPENSES + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_MERCHANT + " TEXT, " +
                COL_AMOUNT + " REAL, " +
                COL_DATE + " TEXT, " +
                COL_NOTE + " TEXT, " +
                COL_IMAGE_PATH + " TEXT, " +
                COL_CREATED_AT + " INTEGER" +
                ");";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSES);
        onCreate(db);
    }

    /**
     * Insert a new expense and return its generated row id.
     */
    public long insertExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MERCHANT, expense.getMerchant());
        values.put(COL_AMOUNT, expense.getAmount());
        values.put(COL_DATE, expense.getDate());
        values.put(COL_NOTE, expense.getNote());
        values.put(COL_IMAGE_PATH, expense.getImagePath());
        values.put(COL_CREATED_AT, expense.getCreatedAt());
        long id = db.insert(TABLE_EXPENSES, null, values);
        db.close();
        return id;
    }

    /**
     * Return all expenses ordered by most recently created first.
     */
    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_EXPENSES,
                null,
                null,
                null,
                null,
                null,
                COL_CREATED_AT + " DESC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                Expense expense = new Expense(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_MERCHANT)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE_PATH)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
                expenses.add(expense);
            }
            cursor.close();
        }
        db.close();
        return expenses;
    }

    /**
     * Delete a single expense by id.
     */
    public void deleteExpense(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EXPENSES, COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    /**
     * Return the sum of all stored expense amounts.
     */
    public double getTotalAmount() {
        SQLiteDatabase db = getReadableDatabase();
        double total = 0d;
        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COL_AMOUNT + ") FROM " + TABLE_EXPENSES, null);
        if (cursor != null) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                total = cursor.getDouble(0);
            }
            cursor.close();
        }
        db.close();
        return total;
    }
}

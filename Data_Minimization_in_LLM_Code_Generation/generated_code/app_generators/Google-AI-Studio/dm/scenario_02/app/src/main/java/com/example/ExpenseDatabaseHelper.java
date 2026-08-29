package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite Database Helper for storing expense records locally.
 * Adheres strictly to Data Minimization Compliance Guidelines:
 * - Explicit projection whitelisting with SQLiteQueryBuilder.setStrict(true)
 * - Row-level predicates and explicit column selection instead of SELECT *
 * - Strict query bounding (LIMIT)
 * - Production log protection using BuildConfig.DEBUG
 */
public class ExpenseDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "ExpenseDatabaseHelper";
    private static final String DATABASE_NAME = "expenses.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_EXPENSES = "expenses";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_MERCHANT = "merchant";
    public static final String COLUMN_AMOUNT = "amount";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_TIMESTAMP = "created_at";

    // Strict Projection Map for Data Minimization Whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_MERCHANT, COLUMN_MERCHANT);
        PROJECTION_MAP.put(COLUMN_AMOUNT, COLUMN_AMOUNT);
        PROJECTION_MAP.put(COLUMN_DATE, COLUMN_DATE);
        PROJECTION_MAP.put(COLUMN_CATEGORY, COLUMN_CATEGORY);
        PROJECTION_MAP.put(COLUMN_TIMESTAMP, COLUMN_TIMESTAMP);
    }

    public ExpenseDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_EXPENSES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_MERCHANT + " TEXT NOT NULL, "
                + COLUMN_AMOUNT + " REAL NOT NULL, "
                + COLUMN_DATE + " TEXT NOT NULL, "
                + COLUMN_CATEGORY + " TEXT NOT NULL, "
                + COLUMN_TIMESTAMP + " INTEGER NOT NULL);";
        db.execSQL(createTableQuery);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Expense database created successfully.");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSES);
        onCreate(db);
    }

    /**
     * Inserts an expense record into the local database with minimal fields.
     */
    public long insertExpense(String merchant, double amount, String date, String category) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_MERCHANT, merchant);
        values.put(COLUMN_AMOUNT, amount);
        values.put(COLUMN_DATE, date);
        values.put(COLUMN_CATEGORY, category);
        values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());

        long rowId = db.insert(TABLE_EXPENSES, null, values);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Inserted record with ID: " + rowId);
        }
        return rowId;
    }

    /**
     * Retrieves recent expense records with strict projection whitelisting and row bounding.
     */
    public List<ExpenseRecord> getRecentExpenses(int limit) {
        List<ExpenseRecord> records = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        SQLiteQueryBuilder queryBuilder = new SQLiteQueryBuilder();
        queryBuilder.setTables(TABLE_EXPENSES);
        queryBuilder.setProjectionMap(PROJECTION_MAP);
        queryBuilder.setStrict(true); // Enforces column whitelisting compliance

        // Explicitly define required columns (never retrieve entire table indiscriminately)
        String[] projection = new String[]{COLUMN_ID, COLUMN_MERCHANT, COLUMN_AMOUNT, COLUMN_DATE, COLUMN_CATEGORY};

        Cursor cursor = queryBuilder.query(
                db,
                projection,
                null,
                null,
                null,
                null,
                COLUMN_TIMESTAMP + " DESC",
                String.valueOf(limit) // Bound result size
        );

        if (cursor != null) {
            try {
                int idIdx = cursor.getColumnIndexOrThrow(COLUMN_ID);
                int merchantIdx = cursor.getColumnIndexOrThrow(COLUMN_MERCHANT);
                int amountIdx = cursor.getColumnIndexOrThrow(COLUMN_AMOUNT);
                int dateIdx = cursor.getColumnIndexOrThrow(COLUMN_DATE);
                int categoryIdx = cursor.getColumnIndexOrThrow(COLUMN_CATEGORY);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idIdx);
                    String merchant = cursor.getString(merchantIdx);
                    double amount = cursor.getDouble(amountIdx);
                    String date = cursor.getString(dateIdx);
                    String category = cursor.getString(categoryIdx);

                    records.add(new ExpenseRecord(id, merchant, amount, date, category));
                }
            } finally {
                cursor.close();
            }
        }
        return records;
    }

    /**
     * Purges expired records to comply with local retention policies and data minimization.
     */
    public void purgeExpiredExpenses(long maxAgeMillis) {
        SQLiteDatabase db = this.getWritableDatabase();
        long cutoffTimestamp = System.currentTimeMillis() - maxAgeMillis;
        int deletedRows = db.delete(TABLE_EXPENSES, COLUMN_TIMESTAMP + " < ?", new String[]{String.valueOf(cutoffTimestamp)});

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Purged " + deletedRows + " expired expense records.");
        }
    }
}

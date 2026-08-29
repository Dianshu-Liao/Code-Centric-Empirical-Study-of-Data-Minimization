package com.receiptscanner.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.receiptscanner.BuildConfig;
import com.receiptscanner.db.ExpenseContract.ExpenseEntry;
import com.receiptscanner.model.Expense;
import com.receiptscanner.security.SecurityUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Database helper for local expense storage.
 *
 * Data minimization practices:
 * - SQLiteQueryBuilder with setProjectionMap() for column whitelisting
 * - setStrict(true) to reject unknown columns
 * - Explicit projections on all queries (no SELECT *)
 * - Automatic data retention cleanup (expired records purged)
 * - Sensitive columns encrypted at rest via SecurityUtils
 * - No logging of raw data in release builds
 */
public class ExpenseDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "ExpenseDbHelper";
    private static final String DATABASE_NAME = "expenses.db";
    private static final int DATABASE_VERSION = 1;

    /** Default retention period: 365 days. */
    public static final int DEFAULT_RETENTION_DAYS = 365;

    /** Maximum number of results per query to bound memory usage. */
    private static final int MAX_QUERY_RESULTS = 500;

    public ExpenseDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(ExpenseEntry.SQL_CREATE_TABLE);
        db.execSQL(ExpenseEntry.SQL_CREATE_DATE_INDEX);
        db.execSQL(ExpenseEntry.SQL_CREATE_EXPIRY_INDEX);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future migrations here
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enforce foreign keys (for future schema expansion)
        db.setForeignKeyConstraintsEnabled(true);
    }

    /**
     * Inserts a new expense record.
     *
     * @return The row ID of the new record, or -1 on failure
     */
    public long insertExpense(ContentValues values) {
        SQLiteDatabase db = getWritableDatabase();
        long id = db.insert(ExpenseEntry.TABLE_NAME, null, values);
        if (BuildConfig.ENABLE_LOGGING && id != -1) {
            android.util.Log.d(TAG, "Inserted expense row: " + id);
        }
        return id;
    }

    /**
     * Queries all expenses with explicit projection and bounded results.
     * Uses SQLiteQueryBuilder with projection map for column whitelisting.
     *
     * @return List of Expense objects, newest first
     */
    public List<Expense> queryAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ExpenseEntry.TABLE_NAME);
        qb.setProjectionMap(ExpenseContract.PROJECTION_MAP);
        qb.setStrict(true);

        Cursor cursor = null;
        try {
            cursor = qb.query(db,
                    ExpenseContract.FULL_PROJECTION,  // explicit projection
                    null,                             // no selection
                    null,                             // no selection args
                    null,                             // no groupBy
                    null,                             // no having
                    ExpenseEntry.COLUMN_DATE + " DESC, " + ExpenseEntry._ID + " DESC",
                    String.valueOf(MAX_QUERY_RESULTS) // LIMIT to bound results
            );

            while (cursor.moveToNext()) {
                expenses.add(Expense.fromCursor(cursor));
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Query failed", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return expenses;
    }

    /**
     * Queries expenses filtered by category with explicit projection.
     */
    public List<Expense> queryByCategory(String category) {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ExpenseEntry.TABLE_NAME);
        qb.setProjectionMap(ExpenseContract.PROJECTION_MAP);
        qb.setStrict(true);

        Cursor cursor = null;
        try {
            cursor = qb.query(db,
                    ExpenseContract.FULL_PROJECTION,
                    ExpenseEntry.COLUMN_CATEGORY + " = ?",
                    new String[]{category},
                    null, null,
                    ExpenseEntry.COLUMN_DATE + " DESC",
                    String.valueOf(MAX_QUERY_RESULTS)
            );

            while (cursor.moveToNext()) {
                expenses.add(Expense.fromCursor(cursor));
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Category query failed", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return expenses;
    }

    /**
     * Queries a single expense by ID.
     */
    public Expense queryById(long id) {
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ExpenseEntry.TABLE_NAME);
        qb.setProjectionMap(ExpenseContract.PROJECTION_MAP);
        qb.setStrict(true);

        Cursor cursor = null;
        try {
            cursor = qb.query(db,
                    ExpenseContract.FULL_PROJECTION,
                    ExpenseEntry._ID + " = ?",
                    new String[]{String.valueOf(id)},
                    null, null, null, "1"
            );

            if (cursor.moveToFirst()) {
                return Expense.fromCursor(cursor);
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Query by ID failed", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }

    /**
     * Deletes an expense by ID.
     *
     * @return Number of rows deleted
     */
    public int deleteExpense(long id) {
        SQLiteDatabase db = getWritableDatabase();
        int deleted = db.delete(ExpenseEntry.TABLE_NAME,
                ExpenseEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
        if (BuildConfig.ENABLE_LOGGING) {
            android.util.Log.d(TAG, "Deleted " + deleted + " expense(s), id=" + id);
        }
        return deleted;
    }

    /**
     * Updates an existing expense.
     *
     * @return Number of rows updated
     */
    public int updateExpense(long id, ContentValues values) {
        SQLiteDatabase db = getWritableDatabase();
        int updated = db.update(ExpenseEntry.TABLE_NAME, values,
                ExpenseEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
        if (BuildConfig.ENABLE_LOGGING) {
            android.util.Log.d(TAG, "Updated " + updated + " expense(s), id=" + id);
        }
        return updated;
    }

    /**
     * Purges expired records per the data retention policy.
     * Should be called periodically (e.g., on app launch via lifecycle observer).
     *
     * @return Number of purged records
     */
    public int purgeExpiredRecords() {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = ExpenseEntry.COLUMN_EXPIRES_AT + " < ?";
        String[] whereArgs = new String[]{String.valueOf(System.currentTimeMillis())};

        int purged = db.delete(ExpenseEntry.TABLE_NAME, whereClause, whereArgs);
        if (BuildConfig.ENABLE_LOGGING && purged > 0) {
            android.util.Log.d(TAG, "Purged " + purged + " expired expense record(s)");
        }
        return purged;
    }

    /**
     * Deletes all expense records and invalidates encryption keys.
     * Called on user-requested data reset.
     */
    public void deleteAllData(Context context) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(ExpenseEntry.TABLE_NAME, null, null);
        SecurityUtils.deleteKey();
        // Reinitialize key for future use
        SecurityUtils.initKeyStore();
        if (BuildConfig.ENABLE_LOGGING) {
            android.util.Log.d(TAG, "All expense data and keys purged");
        }
    }

    /**
     * Returns the total expense amount for a date range using explicit aggregation.
     */
    public long getTotalForDateRange(String startDate, String endDate) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(ExpenseEntry.TABLE_NAME,
                    new String[]{"SUM(" + ExpenseEntry.COLUMN_AMOUNT + ")"},
                    ExpenseEntry.COLUMN_DATE + " BETWEEN ? AND ?",
                    new String[]{startDate, endDate},
                    null, null, null);
            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.e(TAG, "Total query failed", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return 0;
    }
}

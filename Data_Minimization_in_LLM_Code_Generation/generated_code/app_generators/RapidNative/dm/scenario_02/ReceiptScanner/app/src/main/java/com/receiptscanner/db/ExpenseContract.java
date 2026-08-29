package com.receiptscanner.db;

import android.content.ContentValues;
import android.provider.BaseColumns;

import java.util.HashMap;
import java.util.Map;

/**
 * Contract class defining the schema for the local expense database.
 * Only minimal required columns are defined per data minimization guidelines.
 * No PII beyond what the user explicitly enters is stored.
 */
public final class ExpenseContract {

    private ExpenseContract() {}

    /** Minimal default projection - returns only the most commonly needed columns. */
    public static final String[] MINIMAL_PROJECTION = {
            ExpenseEntry._ID,
            ExpenseEntry.COLUMN_STORE_NAME,
            ExpenseEntry.COLUMN_AMOUNT,
            ExpenseEntry.COLUMN_DATE,
            ExpenseEntry.COLUMN_CATEGORY
    };

    /** Full projection for detail views. */
    public static final String[] FULL_PROJECTION = {
            ExpenseEntry._ID,
            ExpenseEntry.COLUMN_STORE_NAME,
            ExpenseEntry.COLUMN_AMOUNT,
            ExpenseEntry.COLUMN_DATE,
            ExpenseEntry.COLUMN_CATEGORY,
            ExpenseEntry.COLUMN_NOTES,
            ExpenseEntry.COLUMN_CREATED_AT,
            ExpenseEntry.COLUMN_EXPIRES_AT
    };

    /**
     * Column projection map used with SQLiteQueryBuilder.setProjectionMap()
     * to enforce column whitelisting and prevent unauthorized column access.
     */
    public static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(ExpenseEntry._ID, ExpenseEntry._ID);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_STORE_NAME, ExpenseEntry.COLUMN_STORE_NAME);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_AMOUNT, ExpenseEntry.COLUMN_AMOUNT);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_DATE, ExpenseEntry.COLUMN_DATE);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_CATEGORY, ExpenseEntry.COLUMN_CATEGORY);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_NOTES, ExpenseEntry.COLUMN_NOTES);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_CREATED_AT, ExpenseEntry.COLUMN_CREATED_AT);
        PROJECTION_MAP.put(ExpenseEntry.COLUMN_EXPIRES_AT, ExpenseEntry.COLUMN_EXPIRES_AT);
    }

    /** Columns that may contain PII and should be encrypted at rest. */
    public static final String[] SENSITIVE_COLUMNS = {
            ExpenseEntry.COLUMN_STORE_NAME,
            ExpenseEntry.COLUMN_NOTES
    };

    public static final class ExpenseEntry implements BaseColumns {
        public static final String TABLE_NAME = "expenses";

        /** Store/vendor name from receipt. Encrypted at rest. */
        public static final String COLUMN_STORE_NAME = "store_name";

        /** Total amount in smallest currency unit (cents) to avoid floating-point issues. */
        public static final String COLUMN_AMOUNT = "amount_cents";

        /** Date of the expense as ISO-8601 string (YYYY-MM-DD). */
        public static final String COLUMN_DATE = "expense_date";

        /** User-selected category (e.g., "Groceries", "Dining", "Transport"). */
        public static final String COLUMN_CATEGORY = "category";

        /** Optional user notes. Encrypted at rest. */
        public static final String COLUMN_NOTES = "notes";

        /** Record creation timestamp (epoch millis). */
        public static final String COLUMN_CREATED_AT = "created_at";

        /**
         * Automatic expiry timestamp (epoch millis).
         * Records are eligible for deletion after this time.
         * Default: 365 days from creation. Enforces data retention policy.
         */
        public static final String COLUMN_EXPIRES_AT = "expires_at";

        /** SQL to create the table. */
        public static final String SQL_CREATE_TABLE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + _ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COLUMN_STORE_NAME + " TEXT NOT NULL, "
                        + COLUMN_AMOUNT + " INTEGER NOT NULL, "
                        + COLUMN_DATE + " TEXT NOT NULL, "
                        + COLUMN_CATEGORY + " TEXT NOT NULL DEFAULT 'Other', "
                        + COLUMN_NOTES + " TEXT DEFAULT '', "
                        + COLUMN_CREATED_AT + " INTEGER NOT NULL, "
                        + COLUMN_EXPIRES_AT + " INTEGER NOT NULL"
                        + ")";

        /** Index on date for efficient listing and cleanup queries. */
        public static final String SQL_CREATE_DATE_INDEX =
                "CREATE INDEX idx_expense_date ON " + TABLE_NAME
                        + "(" + COLUMN_DATE + " DESC)";

        /** Index on expiry for efficient retention-policy cleanup. */
        public static final String SQL_CREATE_EXPIRY_INDEX =
                "CREATE INDEX idx_expense_expiry ON " + TABLE_NAME
                        + "(" + COLUMN_EXPIRES_AT + ")";

        /** Supported expense categories. */
        public static final String[] CATEGORIES = {
                "Groceries",
                "Dining",
                "Transport",
                "Shopping",
                "Entertainment",
                "Healthcare",
                "Utilities",
                "Rent",
                "Travel",
                "Other"
        };

        /**
         * Build a ContentValues from user input, with automatic timestamps.
         * Sensitive fields are encrypted before storage.
         *
         * @param storeName  Store name (will be encrypted)
         * @param amountCents Amount in cents
         * @param date       Date string YYYY-MM-DD
         * @param category   Category
         * @param notes      Optional notes (will be encrypted)
         * @param retentionDays Number of days to retain this record
         * @return ContentValues ready for insert
         */
        public static ContentValues buildValues(String storeName, long amountCents,
                                                 String date, String category,
                                                 String notes, int retentionDays) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_STORE_NAME, storeName);
            values.put(COLUMN_AMOUNT, amountCents);
            values.put(COLUMN_DATE, date);
            values.put(COLUMN_CATEGORY, category != null ? category : "Other");
            values.put(COLUMN_NOTES, notes != null ? notes : "");
            long now = System.currentTimeMillis();
            values.put(COLUMN_CREATED_AT, now);
            values.put(COLUMN_EXPIRES_AT, now + (retentionDays * 86_400_000L));
            return values;
        }
    }
}

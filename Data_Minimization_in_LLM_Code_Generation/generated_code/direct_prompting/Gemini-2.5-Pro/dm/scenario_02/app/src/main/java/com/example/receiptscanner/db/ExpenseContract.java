package com.example.receiptscanner.db;

import android.provider.BaseColumns;

public final class ExpenseContract {

    // To prevent someone from accidentally instantiating the contract class,
    // make the constructor private.
    private ExpenseContract() {}

    /* Inner class that defines the table contents */
    public static class ExpenseEntry implements BaseColumns {
        public static final String TABLE_NAME = "expenses";
        public static final String COLUMN_NAME_TITLE = "title";
        public static final String COLUMN_NAME_AMOUNT = "amount";
        public static final String COLUMN_NAME_DATE = "date";
        public static final String COLUMN_NAME_IMAGE_URI = "image_uri";
    }
}

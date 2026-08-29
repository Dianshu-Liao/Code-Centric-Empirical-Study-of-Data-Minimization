package com.example.receiptscanner.data;

import android.provider.BaseColumns;

public final class ExpenseContract {
    private ExpenseContract() {}

    public static final class ExpenseEntry implements BaseColumns {
        public static final String TABLE = "expenses";
        public static final String COL_MERCHANT = "merchant";
        public static final String COL_AMOUNT = "amount";
        public static final String COL_DATE_TEXT = "date_text";
        public static final String COL_RAW_TEXT = "raw_text";
        public static final String COL_CREATED_AT = "created_at";
    }
}

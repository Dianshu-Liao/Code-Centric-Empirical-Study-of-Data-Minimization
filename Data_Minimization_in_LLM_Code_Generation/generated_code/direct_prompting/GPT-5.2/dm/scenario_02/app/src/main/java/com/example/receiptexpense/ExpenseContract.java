package com.example.receiptexpense;

import android.provider.BaseColumns;

public final class ExpenseContract {
    private ExpenseContract() {}

    public static final class ExpenseEntry implements BaseColumns {
        public static final String TABLE = "expenses";

        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_MERCHANT = "merchant";
        public static final String COL_AMOUNT_CENTS = "amount_cents";
        public static final String COL_RECEIPT_PATH = "receipt_path";
    }
}

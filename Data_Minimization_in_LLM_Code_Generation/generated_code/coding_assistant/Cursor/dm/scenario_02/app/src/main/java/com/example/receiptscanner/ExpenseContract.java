package com.example.receiptscanner;

import android.provider.BaseColumns;

import java.util.HashMap;
import java.util.Map;

public final class ExpenseContract {
    private ExpenseContract() {
    }

    public static final class Expenses implements BaseColumns {
        public static final String TABLE_NAME = "expenses";
        public static final String COL_MERCHANT = "merchant";
        public static final String COL_AMOUNT_CENTS = "amount_cents";
        public static final String COL_CURRENCY_CODE = "currency_code";
        public static final String COL_EXPENSE_DATE = "expense_date";
        public static final String COL_CATEGORY = "category";
        public static final String COL_CREATED_AT = "created_at";

        public static final String[] PROJECTION_LIST = new String[]{
                _ID,
                COL_MERCHANT,
                COL_AMOUNT_CENTS,
                COL_CURRENCY_CODE,
                COL_EXPENSE_DATE,
                COL_CATEGORY,
                COL_CREATED_AT
        };

        public static final Map<String, String> PROJECTION_MAP = createProjectionMap();

        private static Map<String, String> createProjectionMap() {
            Map<String, String> map = new HashMap<>();
            map.put(_ID, TABLE_NAME + "." + _ID);
            map.put(COL_MERCHANT, TABLE_NAME + "." + COL_MERCHANT);
            map.put(COL_AMOUNT_CENTS, TABLE_NAME + "." + COL_AMOUNT_CENTS);
            map.put(COL_CURRENCY_CODE, TABLE_NAME + "." + COL_CURRENCY_CODE);
            map.put(COL_EXPENSE_DATE, TABLE_NAME + "." + COL_EXPENSE_DATE);
            map.put(COL_CATEGORY, TABLE_NAME + "." + COL_CATEGORY);
            map.put(COL_CREATED_AT, TABLE_NAME + "." + COL_CREATED_AT);
            return map;
        }
    }
}

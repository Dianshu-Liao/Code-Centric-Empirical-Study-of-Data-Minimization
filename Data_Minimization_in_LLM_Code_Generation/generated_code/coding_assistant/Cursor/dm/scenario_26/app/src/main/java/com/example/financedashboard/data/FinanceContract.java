package com.example.financedashboard.data;

import android.net.Uri;
import android.provider.BaseColumns;

import java.util.HashMap;
import java.util.Map;

public final class FinanceContract {

    private FinanceContract() {
    }

    public static final String AUTHORITY = "com.example.financedashboard.provider";
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + AUTHORITY);

    public static final class Accounts implements BaseColumns {
        public static final String TABLE_NAME = "accounts";
        public static final Uri CONTENT_URI = BASE_CONTENT_URI.buildUpon().appendPath(TABLE_NAME).build();

        public static final String COLUMN_NAME = "name";
        public static final String COLUMN_TYPE = "type";
        public static final String COLUMN_BALANCE_CENTS = "balance_cents";
        public static final String COLUMN_ACCOUNT_NUMBER_ENCRYPTED = "account_number_encrypted";
        public static final String COLUMN_UPDATED_AT_MS = "updated_at_ms";

        public static final String[] SAFE_DEFAULT_PROJECTION = new String[]{
                _ID,
                COLUMN_NAME,
                COLUMN_TYPE,
                COLUMN_BALANCE_CENTS,
                COLUMN_UPDATED_AT_MS
        };

        public static Map<String, String> projectionMap() {
            Map<String, String> map = new HashMap<>();
            map.put(_ID, TABLE_NAME + "." + _ID);
            map.put(COLUMN_NAME, TABLE_NAME + "." + COLUMN_NAME);
            map.put(COLUMN_TYPE, TABLE_NAME + "." + COLUMN_TYPE);
            map.put(COLUMN_BALANCE_CENTS, TABLE_NAME + "." + COLUMN_BALANCE_CENTS);
            map.put(COLUMN_UPDATED_AT_MS, TABLE_NAME + "." + COLUMN_UPDATED_AT_MS);
            return map;
        }
    }
}

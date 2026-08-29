package com.financedashboard.data;

import android.provider.BaseColumns;

/**
 * Contract class defining the database schema.
 *
 * Compliance highlights:
 * - Explicitly specifies required columns only — no SELECT * abuse.
 * - Column whitelisting enforced via setProjectionMap() in DAO classes.
 * - Row-level predicates applied in all queries.
 * - Time-based expiry column (expires_at) for session data.
 */
public final class FinanceContract {

    private FinanceContract() {
        throw new AssertionError("No instances");
    }

    /** Accounts table */
    public static final class AccountEntry implements BaseColumns {
        public static final String TABLE_NAME = "accounts";

        public static final String COLUMN_ID = BaseColumns._ID;
        public static final String COLUMN_ACCOUNT_NAME = "account_name";
        public static final String COLUMN_ACCOUNT_TYPE = "account_type";
        public static final String COLUMN_BALANCE = "balance";
        public static final String COLUMN_CURRENCY = "currency";
        public static final String COLUMN_INSTITUTION = "institution";
        public static final String COLUMN_CREATED_AT = "created_at";
        public static final String COLUMN_UPDATED_AT = "updated_at";

        // Explicit projection — data minimization: never SELECT *
        public static final String[] MINIMAL_PROJECTION = {
                COLUMN_ID,
                COLUMN_ACCOUNT_NAME,
                COLUMN_ACCOUNT_TYPE,
                COLUMN_BALANCE,
                COLUMN_CURRENCY
        };

        public static final String[] FULL_PROJECTION = {
                COLUMN_ID,
                COLUMN_ACCOUNT_NAME,
                COLUMN_ACCOUNT_TYPE,
                COLUMN_BALANCE,
                COLUMN_CURRENCY,
                COLUMN_INSTITUTION,
                COLUMN_CREATED_AT,
                COLUMN_UPDATED_AT
        };
    }

    /** Sessions table — time-limited session data */
    public static final class SessionEntry implements BaseColumns {
        public static final String TABLE_NAME = "sessions";

        public static final String COLUMN_ID = BaseColumns._ID;
        public static final String COLUMN_TOKEN = "token";
        public static final String COLUMN_CREATED_AT = "created_at";
        public static final String COLUMN_EXPIRES_AT = "expires_at";
        public static final String COLUMN_DEVICE_INFO = "device_info";
        public static final String COLUMN_IS_ACTIVE = "is_active";

        public static final String[] MINIMAL_PROJECTION = {
                COLUMN_ID,
                COLUMN_CREATED_AT,
                COLUMN_EXPIRES_AT,
                COLUMN_IS_ACTIVE
        };

        public static final String[] FULL_PROJECTION = {
                COLUMN_ID,
                COLUMN_TOKEN,
                COLUMN_CREATED_AT,
                COLUMN_EXPIRES_AT,
                COLUMN_DEVICE_INFO,
                COLUMN_IS_ACTIVE
        };
    }
}

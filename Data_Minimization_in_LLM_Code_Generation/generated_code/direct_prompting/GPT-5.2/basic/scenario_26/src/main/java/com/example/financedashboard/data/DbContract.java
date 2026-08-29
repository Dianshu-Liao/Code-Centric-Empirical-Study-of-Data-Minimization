package com.example.financedashboard.data;

import android.provider.BaseColumns;

public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "finance_dashboard.db";
    public static final int DB_VERSION = 1;

    public static final class Accounts implements BaseColumns {
        private Accounts() {}
        public static final String TABLE = "accounts";
        public static final String COL_ACCOUNT_ID = "account_id";
        public static final String COL_NAME = "name";
        public static final String COL_EMAIL = "email";
        public static final String COL_CURRENCY = "currency";
    }

    public static final class Sessions implements BaseColumns {
        private Sessions() {}
        public static final String TABLE = "sessions";
        public static final String COL_TOKEN = "token";
        public static final String COL_DEVICE_NAME = "device_name";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }
}

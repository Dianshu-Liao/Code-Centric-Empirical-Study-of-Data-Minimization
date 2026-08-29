package com.example.financedashboard.data;

import android.provider.BaseColumns;

public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "finance_dashboard.db";
    public static final int DB_VERSION = 1;

    public static final class Accounts implements BaseColumns {
        private Accounts() {}
        public static final String TABLE = "accounts";
        public static final String COL_DISPLAY_NAME = "display_name";
        public static final String COL_ACCOUNT_ALIAS = "account_alias";
    }

    public static final class Sessions implements BaseColumns {
        private Sessions() {}
        public static final String TABLE = "sessions";
        public static final String COL_TOKEN_ENC = "token_enc";
        public static final String COL_TOKEN_IV = "token_iv";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }
}

package com.example.scenario21.data;

import android.provider.BaseColumns;

public final class SessionContract {
    private SessionContract() {
    }

    public static final class SessionEntry implements BaseColumns {
        public static final String TABLE_NAME = "sessions";
        public static final String COLUMN_USERNAME = "username";
        public static final String COLUMN_ISSUED_AT = "issued_at";
        public static final String COLUMN_EXPIRES_AT = "expires_at";

        private SessionEntry() {
        }
    }
}

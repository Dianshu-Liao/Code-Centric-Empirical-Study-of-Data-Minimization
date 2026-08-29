package com.example.drafts.data;

import android.provider.BaseColumns;

public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "drafts.db";
    public static final int DB_VERSION = 1;

    public static final class Drafts implements BaseColumns {
        private Drafts() {}

        public static final String TABLE = "drafts";

        // Data minimization: store only the draft text and timestamps needed for retention.
        public static final String COL_MESSAGE = "message";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }
}

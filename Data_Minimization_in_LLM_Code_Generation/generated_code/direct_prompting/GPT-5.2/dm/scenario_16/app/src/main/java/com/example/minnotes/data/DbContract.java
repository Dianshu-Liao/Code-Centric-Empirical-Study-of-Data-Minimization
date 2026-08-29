package com.example.minnotes.data;

import android.provider.BaseColumns;

public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "notes.db";
    public static final int DB_VERSION = 1;

    public static final class Notes implements BaseColumns {
        private Notes() {}

        public static final String TABLE = "notes";

        public static final String COL_TITLE = "title";
        public static final String COL_BODY = "body";
        public static final String COL_UPDATED_AT = "updated_at_ms";

        // Minimal projections
        public static final String[] PROJECTION_LIST = new String[] {
                _ID, COL_TITLE, COL_UPDATED_AT
        };

        public static final String[] PROJECTION_EDIT = new String[] {
                _ID, COL_TITLE, COL_BODY, COL_UPDATED_AT
        };
    }
}

package com.example.scenario27.data;

import android.net.Uri;
import android.provider.BaseColumns;

public final class ProfileContract {
    private ProfileContract() {
    }

    public static final String AUTHORITY = "com.example.scenario27.provider";
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/" + ProfileEntry.TABLE_NAME);

    public static final class ProfileEntry implements BaseColumns {
        public static final String TABLE_NAME = "user_profile";
        public static final String COLUMN_USER_ID = "user_id";
        public static final String COLUMN_NAME = "display_name";
        public static final String COLUMN_EMAIL = "email";
        public static final String COLUMN_UPDATED_AT = "updated_at";
    }
}

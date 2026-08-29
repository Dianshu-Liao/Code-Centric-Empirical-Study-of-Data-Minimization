package com.example.scenario16notes.data;

import android.provider.BaseColumns;

public final class NotesContract {
    private NotesContract() {
    }

    public static final class NotesTable implements BaseColumns {
        public static final String TABLE_NAME = "notes";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_CONTENT_CIPHER = "content_cipher";
        public static final String COLUMN_CONTENT_IV = "content_iv";
        public static final String COLUMN_UPDATED_AT = "updated_at";
        public static final String COLUMN_EXPIRES_AT = "expires_at";
    }
}

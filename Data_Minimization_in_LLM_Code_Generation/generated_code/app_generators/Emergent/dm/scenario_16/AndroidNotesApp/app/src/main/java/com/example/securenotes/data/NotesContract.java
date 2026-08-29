package com.example.securenotes.data;

import android.provider.BaseColumns;

/** Single source of truth for table/column names (enables column whitelisting). */
public final class NotesContract implements BaseColumns {

    private NotesContract() { }

    public static final String TABLE = "notes";

    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";        // stored encrypted
    public static final String COL_BODY = "body";          // stored encrypted
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_UPDATED_AT = "updated_at";
}

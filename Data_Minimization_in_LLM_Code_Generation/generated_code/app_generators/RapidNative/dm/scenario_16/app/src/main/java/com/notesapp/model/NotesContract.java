package com.notesapp.model;

import android.provider.BaseColumns;

/**
 * Contract class defining the minimal schema for the notes database.
 * Each column is explicitly declared — no wildcard queries are permitted.
 */
public final class NotesContract {
    private NotesContract() {}

    public static final String DATABASE_NAME = "notes.db";
    public static final int DATABASE_VERSION = 1;

    public static final class NoteEntry implements BaseColumns {
        public static final String TABLE_NAME = "notes";

        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_CONTENT = "content";
        public static final String COLUMN_CREATED_AT = "created_at";
        public static final String COLUMN_UPDATED_AT = "updated_at";

        /** Explicit projection for list views — excludes full content for data minimization. */
        public static final String[] LIST_PROJECTION = {
            _ID,
            COLUMN_TITLE,
            COLUMN_CREATED_AT,
            COLUMN_UPDATED_AT
        };

        /** Full projection used only when viewing/editing a single note. */
        public static final String[] FULL_PROJECTION = {
            _ID,
            COLUMN_TITLE,
            COLUMN_CONTENT,
            COLUMN_CREATED_AT,
            COLUMN_UPDATED_AT
        };
    }
}

package com.example.notesapp.db;

import android.provider.BaseColumns;

/**
 * Contract class defining the schema of the notes table.
 */
public final class NotesContract {

    private NotesContract() {
    }

    public static final class NoteEntry implements BaseColumns {
        public static final String TABLE_NAME = "notes";
        public static final String COLUMN_TITLE = "title";
        public static final String COLUMN_CONTENT = "content";
        public static final String COLUMN_UPDATED_AT = "updated_at";
    }
}

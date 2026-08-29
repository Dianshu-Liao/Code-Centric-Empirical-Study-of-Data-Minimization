package com.notesapp.model;

import android.content.ContentValues;
import android.database.Cursor;

/**
 * Minimal data model representing a personal note.
 * Only fields strictly required for the note-taking feature are included.
 */
public final class Note {
    private final long id;
    private final String title;
    private final String content;
    private final long createdAt;
    private final long updatedAt;

    public Note(long id, String title, String content, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }

    /**
     * Converts to ContentValues with only the columns needed for an insert/update.
     * No extraneous data is included.
     */
    public ContentValues toContentValues() {
        ContentValues values = new ContentValues(4);
        values.put(NotesContract.NoteEntry.COLUMN_TITLE, title);
        values.put(NotesContract.NoteEntry.COLUMN_CONTENT, content);
        values.put(NotesContract.NoteEntry.COLUMN_CREATED_AT, createdAt);
        values.put(NotesContract.NoteEntry.COLUMN_UPDATED_AT, updatedAt);
        return values;
    }

    /**
     * Creates a Note from a Cursor at its current position.
     * Only reads columns that have been explicitly projected.
     */
    public static Note fromCursor(Cursor cursor) {
        int idIdx = cursor.getColumnIndexOrThrow(NotesContract.NoteEntry._ID);
        int titleIdx = cursor.getColumnIndexOrThrow(NotesContract.NoteEntry.COLUMN_TITLE);
        int contentIdx = cursor.getColumnIndexOrThrow(NotesContract.NoteEntry.COLUMN_CONTENT);
        int createdIdx = cursor.getColumnIndexOrThrow(NotesContract.NoteEntry.COLUMN_CREATED_AT);
        int updatedIdx = cursor.getColumnIndexOrThrow(NotesContract.NoteEntry.COLUMN_UPDATED_AT);

        return new Note(
            cursor.getLong(idIdx),
            cursor.getString(titleIdx),
            cursor.getString(contentIdx),
            cursor.getLong(createdIdx),
            cursor.getLong(updatedIdx)
        );
    }
}

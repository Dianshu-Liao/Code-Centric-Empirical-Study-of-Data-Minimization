package com.example.encryptednotes.data;

/**
 * In-memory model of a note. When {@code body} is null the note was loaded for
 * the list view (title only) and its body has not been decrypted yet, keeping
 * decrypted plaintext out of memory unless actually needed.
 */
public final class Note {

    public final long id;
    public final String title;
    public final String body;      // may be null for list rows
    public final long updatedAt;

    public Note(long id, String title, String body, long updatedAt) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.updatedAt = updatedAt;
    }
}

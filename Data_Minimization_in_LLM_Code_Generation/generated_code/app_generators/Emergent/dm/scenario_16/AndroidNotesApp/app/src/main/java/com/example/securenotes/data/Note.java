package com.example.securenotes.data;

/** Plain in-memory representation of a note (decrypted). */
public final class Note {

    public final long id;
    public final String title;
    public final String body;
    public final long createdAt;
    public final long updatedAt;

    public Note(long id, String title, String body, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}

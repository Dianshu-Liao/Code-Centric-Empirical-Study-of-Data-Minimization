package com.example.diary.data;

/**
 * Immutable in-memory representation of a diary entry.
 *
 * The {@code text} field holds decrypted plaintext only while held in memory for
 * display/editing; it is never persisted in the clear (see {@link DiaryRepository}).
 */
public final class DiaryEntry {

    private final long id;
    private final String text;
    private final Mood mood;
    private final long createdAt;
    private final long updatedAt;

    public DiaryEntry(long id, String text, Mood mood, long createdAt, long updatedAt) {
        this.id = id;
        this.text = text;
        this.mood = mood;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public Mood getMood() {
        return mood;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}

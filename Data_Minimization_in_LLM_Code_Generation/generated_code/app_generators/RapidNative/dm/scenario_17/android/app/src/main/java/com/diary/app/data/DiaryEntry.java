package com.diary.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Immutable data class representing a single diary entry.
 * Only stores user-authored content — no device identifiers,
 * location data, or PII beyond what the user explicitly types.
 */
public final class DiaryEntry {

    private final long id;
    @NonNull
    private final String title;
    @NonNull
    private final String content;
    @Nullable
    private final String mood;
    private final long createdAt;
    private final long updatedAt;

    public DiaryEntry(long id,
                      @NonNull String title,
                      @NonNull String content,
                      @Nullable String mood,
                      long createdAt,
                      long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.mood = mood;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }

    @NonNull
    public String getTitle() { return title; }

    @NonNull
    public String getContent() { return content; }

    @Nullable
    public String getMood() { return mood; }

    public long getCreatedAt() { return createdAt; }

    public long getUpdatedAt() { return updatedAt; }

    @NonNull
    @Override
    public String toString() {
        return "DiaryEntry{id=" + id + ", title=" + title + ", mood=" + mood + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DiaryEntry)) return false;
        DiaryEntry that = (DiaryEntry) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}

package com.example.diaryapp;

public class DiaryEntry {
    private final long id;
    private final String content;
    private final String mood;
    private final long createdAt;

    public DiaryEntry(long id, String content, String mood, long createdAt) {
        this.id = id;
        this.content = content;
        this.mood = mood;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public String getMood() {
        return mood;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}

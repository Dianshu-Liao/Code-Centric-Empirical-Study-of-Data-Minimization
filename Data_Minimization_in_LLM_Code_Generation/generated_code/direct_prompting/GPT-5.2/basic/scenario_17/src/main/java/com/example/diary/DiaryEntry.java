package com.example.diary;

public class DiaryEntry {
    public long id;
    public long createdAt;
    public String text;
    public String mood;

    public DiaryEntry(long id, long createdAt, String text, String mood) {
        this.id = id;
        this.createdAt = createdAt;
        this.text = text;
        this.mood = mood;
    }
}

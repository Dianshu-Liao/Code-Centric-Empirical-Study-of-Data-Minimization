package com.example.diaryapp;

public class DiaryEntry {
    private long id;
    private String entryDate;
    private String moodTag;
    private String content;
    private long updatedAt;

    public DiaryEntry(long id, String entryDate, String moodTag, String content, long updatedAt) {
        this.id = id;
        this.entryDate = entryDate;
        this.moodTag = moodTag;
        this.content = content;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public String getEntryDate() {
        return entryDate;
    }

    public String getMoodTag() {
        return moodTag;
    }

    public String getContent() {
        return content;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}

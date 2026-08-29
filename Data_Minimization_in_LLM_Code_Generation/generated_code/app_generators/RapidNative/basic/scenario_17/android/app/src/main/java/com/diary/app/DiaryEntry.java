package com.diary.app;

public class DiaryEntry {
    private long id;
    private String title;
    private String content;
    private String mood;
    private long createdAt;
    private long updatedAt;

    public DiaryEntry() {}

    public DiaryEntry(String title, String content, String mood) {
        this.title = title;
        this.content = content;
        this.mood = mood;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public DiaryEntry(long id, String title, String content, String mood,
                      long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.mood = mood;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public String getMoodEmoji() {
        if (mood == null || mood.isEmpty()) return "";
        switch (mood) {
            case "happy": return "\uD83D\uDE04";
            case "sad": return "\uD83D\uDE22";
            case "angry": return "\uD83D\uDE20";
            case "excited": return "\uD83E\uDD29";
            case "neutral": return "\uD83D\uDE10";
            case "tired": return "\uD83D\uDE2B";
            case "grateful": return "\uD83D\uDE4F";
            case "anxious": return "\uD83D\uDE30";
            default: return "\uD83D\uDE42";
        }
    }
}

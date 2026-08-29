package com.example.scenario16notes.data;

public class Note {
    private final long id;
    private final String title;
    private final String content;
    private final long updatedAt;
    private final long expiresAt;

    public Note(long id, String title, String content, long updatedAt, long expiresAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.updatedAt = updatedAt;
        this.expiresAt = expiresAt;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }
}

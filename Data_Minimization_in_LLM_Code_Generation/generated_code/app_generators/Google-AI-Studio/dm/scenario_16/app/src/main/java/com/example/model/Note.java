package com.example.model;

public class Note {
    private long id;
    private String title;
    private String content;
    private long timestamp;
    private String category;

    public Note(long id, String title, String content, long timestamp, String category) {
        this.id = id;
        this.title = title != null ? title : "";
        this.content = content != null ? content : "";
        this.timestamp = timestamp;
        this.category = category != null ? category : "General";
    }

    public Note(String title, String content, long timestamp, String category) {
        this(-1, title, content, timestamp, category);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}

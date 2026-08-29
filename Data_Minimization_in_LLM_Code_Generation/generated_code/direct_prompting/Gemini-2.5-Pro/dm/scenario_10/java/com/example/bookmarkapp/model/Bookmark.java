package com.example.bookmarkapp.model;

public class Bookmark {
    private long id;
    private String url;
    private long createdAt;

    public Bookmark(String url) {
        this.url = url;
        this.createdAt = System.currentTimeMillis();
    }

    public Bookmark(long id, String url, long createdAt) {
        this.id = id;
        this.url = url;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}

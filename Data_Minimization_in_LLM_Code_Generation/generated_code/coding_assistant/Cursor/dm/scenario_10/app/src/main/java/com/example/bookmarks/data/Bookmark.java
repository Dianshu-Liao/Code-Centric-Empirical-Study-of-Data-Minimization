package com.example.bookmarks.data;

public class Bookmark {
    private final long id;
    private final String title;
    private final String url;
    private final long createdAtEpochMs;
    private final long expiresAtEpochMs;

    public Bookmark(long id, String title, String url, long createdAtEpochMs, long expiresAtEpochMs) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.createdAtEpochMs = createdAtEpochMs;
        this.expiresAtEpochMs = expiresAtEpochMs;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public long getCreatedAtEpochMs() {
        return createdAtEpochMs;
    }

    public long getExpiresAtEpochMs() {
        return expiresAtEpochMs;
    }
}

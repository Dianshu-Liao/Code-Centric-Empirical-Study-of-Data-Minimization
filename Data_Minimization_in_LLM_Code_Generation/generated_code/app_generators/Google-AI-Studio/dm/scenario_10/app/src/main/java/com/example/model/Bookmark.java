package com.example.model;

/**
 * Data model for a bookmarked article.
 * Data Minimization Compliance: Contains only strictly necessary fields (id, title, url, createdAt)
 * without persistent device identifiers, tracking tokens, or user PII.
 */
public class Bookmark {
    private final long id;
    private final String title;
    private final String url;
    private final long createdAt;

    public Bookmark(long id, String title, String url, long createdAt) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.createdAt = createdAt;
    }

    public Bookmark(String title, String url) {
        this(-1, title, url, System.currentTimeMillis());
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

    public long getCreatedAt() {
        return createdAt;
    }
}

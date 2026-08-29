package com.example;

/**
 * Data model for cached search history items.
 * Adheres to data minimization by exposing only explicit, non-sensitive attributes.
 */
public class SearchItem {
    private final long id;
    private final String query;
    private final String category;
    private final long timestamp;

    public SearchItem(long id, String query, String category, long timestamp) {
        this.id = id;
        this.query = query != null ? query.trim() : "";
        this.category = category != null ? category.trim() : "General";
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getQuery() {
        return query;
    }

    public String getCategory() {
        return category;
    }

    public long getTimestamp() {
        return timestamp;
    }
}

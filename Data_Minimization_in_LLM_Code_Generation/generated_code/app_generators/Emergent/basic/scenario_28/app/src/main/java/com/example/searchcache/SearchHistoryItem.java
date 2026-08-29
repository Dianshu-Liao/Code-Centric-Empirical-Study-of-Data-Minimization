package com.example.searchcache;

/**
 * Simple immutable model representing one cached search query entry.
 */
public class SearchHistoryItem {

    private final long id;
    private final String query;
    private final long timestamp;

    public SearchHistoryItem(long id, String query, long timestamp) {
        this.id = id;
        this.query = query;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getQuery() {
        return query;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SearchHistoryItem)) return false;
        SearchHistoryItem that = (SearchHistoryItem) o;
        return query != null && query.equals(that.query);
    }

    @Override
    public int hashCode() {
        return query == null ? 0 : query.hashCode();
    }
}

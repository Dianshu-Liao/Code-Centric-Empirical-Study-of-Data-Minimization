package com.example.scenario27.model;

public class SearchHistoryItem {
    private final long id;
    private final String query;
    private final long searchedAtMillis;
    private final long expiresAtMillis;

    public SearchHistoryItem(long id, String query, long searchedAtMillis, long expiresAtMillis) {
        this.id = id;
        this.query = query;
        this.searchedAtMillis = searchedAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public long getId() {
        return id;
    }

    public String getQuery() {
        return query;
    }

    public long getSearchedAtMillis() {
        return searchedAtMillis;
    }

    public long getExpiresAtMillis() {
        return expiresAtMillis;
    }
}

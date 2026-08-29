package com.example.searchcache.data;

/**
 * Plain UI model for a decrypted history row. The decrypted term only ever
 * lives in memory for display and is never persisted in the clear.
 */
public final class SearchHistoryEntry {

    public final long id;
    public final String term;
    public final long createdAt;

    public SearchHistoryEntry(long id, String term, long createdAt) {
        this.id = id;
        this.term = term;
        this.createdAt = createdAt;
    }
}

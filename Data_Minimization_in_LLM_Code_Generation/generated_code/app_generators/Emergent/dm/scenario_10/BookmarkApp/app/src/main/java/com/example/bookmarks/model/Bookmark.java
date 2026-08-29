package com.example.bookmarks.model;

/** Immutable bookmark record. Only fields needed to display/sync an article. */
public final class Bookmark {

    public final String serverId;   // remote identifier (resettable, not a device/hardware id)
    public final String title;
    public final String url;
    public final String note;        // optional user note
    public final long createdAt;     // epoch millis, used for retention/expiry

    public Bookmark(String serverId, String title, String url, String note, long createdAt) {
        this.serverId = serverId;
        this.title = title;
        this.url = url;
        this.note = note == null ? "" : note;
        this.createdAt = createdAt;
    }
}

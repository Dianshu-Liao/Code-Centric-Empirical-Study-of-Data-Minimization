package com.example.bookmarks.data;

public class Bookmark {
    public String id;
    public String title;
    public String url;
    public long createdAt;

    public Bookmark() { }

    public Bookmark(String id, String title, String url, long createdAt) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.createdAt = createdAt;
    }
}

package com.example.bookmarksaver.model;

import com.google.gson.annotations.SerializedName;

public class Article {

    // The mock API returns an 'id' field after creation.
    private int id;

    // The mock API requires a 'userId'.
    private int userId;

    private String title;

    // We map our 'url' to the 'body' field of the mock API.
    @SerializedName("body")
    private String url;

    public Article(int userId, String title, String url) {
        this.userId = userId;
        this.title = title;
        this.url = url;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }
}

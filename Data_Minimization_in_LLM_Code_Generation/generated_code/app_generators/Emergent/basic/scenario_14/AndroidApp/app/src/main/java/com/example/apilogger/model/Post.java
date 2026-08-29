package com.example.apilogger.model;

/**
 * Simple immutable model representing a single item returned by the API.
 */
public class Post {

    private final int id;
    private final int userId;
    private final String title;
    private final String body;

    public Post(int id, int userId, String title, String body) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.body = body;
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

    public String getBody() {
        return body;
    }

    @Override
    public String toString() {
        return "#" + id + "  " + title;
    }
}

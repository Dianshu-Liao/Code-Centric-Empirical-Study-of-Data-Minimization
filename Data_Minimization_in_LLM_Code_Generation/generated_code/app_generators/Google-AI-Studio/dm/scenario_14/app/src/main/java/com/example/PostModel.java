package com.example;

/**
 * Data model for remote posts.
 * Adheres to Data Minimization by declaring and parsing strictly required fields.
 */
public class PostModel {
    private final int id;
    private final String title;
    private final String body;

    public PostModel(int id, String title, String body) {
        this.id = id;
        this.title = title != null ? title : "";
        this.body = body != null ? body : "";
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }
}

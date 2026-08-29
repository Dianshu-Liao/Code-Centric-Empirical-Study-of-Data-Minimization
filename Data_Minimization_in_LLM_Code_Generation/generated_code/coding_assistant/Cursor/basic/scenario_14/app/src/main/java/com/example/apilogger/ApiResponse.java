package com.example.apilogger;

public class ApiResponse {
    private final int id;
    private final String title;
    private final boolean completed;

    public ApiResponse(int id, String title, boolean completed) {
        this.id = id;
        this.title = title;
        this.completed = completed;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public boolean isCompleted() {
        return completed;
    }

    @Override
    public String toString() {
        return "id=" + id + "\n"
                + "title=" + title + "\n"
                + "completed=" + completed;
    }
}

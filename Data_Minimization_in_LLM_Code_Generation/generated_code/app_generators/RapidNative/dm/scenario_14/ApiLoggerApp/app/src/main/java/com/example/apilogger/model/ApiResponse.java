package com.example.apilogger.model;

/**
 * Minimal data model for API response deserialization.
 * Only fields required by the feature are included — data minimization compliance.
 */
public class ApiResponse {
    private int id;
    private int userId;
    private String title;
    private String body;

    public ApiResponse() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    @Override
    public String toString() {
        return "ApiResponse{id=" + id + ", userId=" + userId
                + ", title=" + (title != null ? title : "null")
                + ", body=" + (body != null ? body : "null") + "}";
    }
}

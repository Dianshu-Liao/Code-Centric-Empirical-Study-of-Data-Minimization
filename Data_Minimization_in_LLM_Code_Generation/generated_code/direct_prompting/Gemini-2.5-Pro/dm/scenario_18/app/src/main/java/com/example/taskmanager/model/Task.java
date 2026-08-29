package com.example.taskmanager.model;

public class Task {
    private long id;
    private String title;
    private String description;
    private long dueDateMillis;
    private boolean isCompleted;

    public Task(long id, String title, String description, long dueDateMillis, boolean isCompleted) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.dueDateMillis = dueDateMillis;
        this.isCompleted = isCompleted;
    }

    // Getters and setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getDueDateMillis() { return dueDateMillis; }
    public void setDueDateMillis(long dueDateMillis) { this.dueDateMillis = dueDateMillis; }
    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
}

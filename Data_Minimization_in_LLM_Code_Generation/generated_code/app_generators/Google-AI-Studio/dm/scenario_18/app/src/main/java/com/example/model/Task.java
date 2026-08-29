package com.example.model;

/**
 * Task model representing a local user task with privacy and TTL data retention fields.
 */
public class Task {
    private long id;
    private String title;
    private String description;
    private long dueDate;
    private int priority; // 1 = Low, 2 = Medium, 3 = High
    private boolean isCompleted;
    private long createdAt;
    private long expiresAt; // Time-to-live for data minimization retention policy

    public Task() {
        this.createdAt = System.currentTimeMillis();
        this.priority = 2; // Default Medium
        this.isCompleted = false;
        this.expiresAt = 0; // 0 means no explicit expiry until completed
    }

    public Task(long id, String title, String description, long dueDate, int priority, boolean isCompleted, long createdAt, long expiresAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.isCompleted = isCompleted;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getDueDate() { return dueDate; }
    public void setDueDate(long dueDate) { this.dueDate = dueDate; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getExpiresAt() { return expiresAt; }
    public void setExpiresAt(long expiresAt) { this.expiresAt = expiresAt; }
}

package com.example.taskmanager;

import java.io.Serializable;

public class Task implements Serializable {
    private long id;
    private String title;
    private String description;
    private int priority;         // 0 = Low, 1 = Medium, 2 = High
    private long dueDateMillis;   // 0 = no due date
    private long reminderMillis;  // 0 = no reminder
    private boolean completed;
    private long createdAtMillis;
    private long completedAtMillis;

    public Task() {
        this.createdAtMillis = System.currentTimeMillis();
    }

    public Task(String title, String description, int priority,
                long dueDateMillis, long reminderMillis) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.dueDateMillis = dueDateMillis;
        this.reminderMillis = reminderMillis;
        this.completed = false;
        this.createdAtMillis = System.currentTimeMillis();
    }

    // --- Getters and Setters ---

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public long getDueDateMillis() { return dueDateMillis; }
    public void setDueDateMillis(long dueDateMillis) { this.dueDateMillis = dueDateMillis; }

    public long getReminderMillis() { return reminderMillis; }
    public void setReminderMillis(long reminderMillis) { this.reminderMillis = reminderMillis; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) {
        this.completed = completed;
        if (completed && this.completedAtMillis == 0) {
            this.completedAtMillis = System.currentTimeMillis();
        } else if (!completed) {
            this.completedAtMillis = 0;
        }
    }

    public long getCreatedAtMillis() { return createdAtMillis; }
    public void setCreatedAtMillis(long createdAtMillis) { this.createdAtMillis = createdAtMillis; }

    public long getCompletedAtMillis() { return completedAtMillis; }
    public void setCompletedAtMillis(long completedAtMillis) { this.completedAtMillis = completedAtMillis; }

    public String getPriorityLabel() {
        switch (priority) {
            case 2: return "High";
            case 1: return "Medium";
            default: return "Low";
        }
    }
}

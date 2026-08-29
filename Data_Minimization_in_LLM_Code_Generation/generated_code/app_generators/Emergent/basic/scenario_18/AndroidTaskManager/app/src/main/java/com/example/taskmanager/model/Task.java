package com.example.taskmanager.model;

import java.io.Serializable;

/**
 * Plain model object representing a single task.
 */
public class Task implements Serializable {

    public static final int PRIORITY_LOW = 0;
    public static final int PRIORITY_MEDIUM = 1;
    public static final int PRIORITY_HIGH = 2;

    private long id;
    private String title;
    private String description;
    private int priority;
    private long dueDate;       // epoch millis, 0 = no due date
    private long reminderTime;  // epoch millis, 0 = no reminder
    private boolean completed;
    private long createdAt;

    public Task() {
        this.priority = PRIORITY_MEDIUM;
        this.createdAt = System.currentTimeMillis();
    }

    public Task(long id, String title, String description, int priority,
                long dueDate, long reminderTime, boolean completed, long createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.dueDate = dueDate;
        this.reminderTime = reminderTime;
        this.completed = completed;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public long getDueDate() {
        return dueDate;
    }

    public void setDueDate(long dueDate) {
        this.dueDate = dueDate;
    }

    public long getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(long reminderTime) {
        this.reminderTime = reminderTime;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean hasReminder() {
        return reminderTime > 0;
    }

    public boolean hasDueDate() {
        return dueDate > 0;
    }
}

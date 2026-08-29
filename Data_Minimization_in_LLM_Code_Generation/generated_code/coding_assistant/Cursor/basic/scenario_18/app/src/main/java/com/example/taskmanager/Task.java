package com.example.taskmanager;

public class Task {
    private long id;
    private String title;
    private String notes;
    private long dueAtMillis;
    private long remindAtMillis;
    private boolean completed;

    public Task(long id, String title, String notes, long dueAtMillis, long remindAtMillis, boolean completed) {
        this.id = id;
        this.title = title;
        this.notes = notes;
        this.dueAtMillis = dueAtMillis;
        this.remindAtMillis = remindAtMillis;
        this.completed = completed;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public long getDueAtMillis() {
        return dueAtMillis;
    }

    public long getRemindAtMillis() {
        return remindAtMillis;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}

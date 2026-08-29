package com.example.taskmanager.data;

public class Task {
    public long id;
    public String title;
    public String notes;
    public long dueAtMillis;     // 0 = none
    public long remindAtMillis;  // 0 = none
    public boolean completed;
    public long createdAtMillis;
    public long updatedAtMillis;

    public Task() {}

    public Task(long id, String title, String notes, long dueAtMillis, long remindAtMillis,
                boolean completed, long createdAtMillis, long updatedAtMillis) {
        this.id = id;
        this.title = title;
        this.notes = notes;
        this.dueAtMillis = dueAtMillis;
        this.remindAtMillis = remindAtMillis;
        this.completed = completed;
        this.createdAtMillis = createdAtMillis;
        this.updatedAtMillis = updatedAtMillis;
    }
}

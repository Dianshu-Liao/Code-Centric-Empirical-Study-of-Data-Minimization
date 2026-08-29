package com.example.taskmanager.data;

public class Task {
    public long id;
    public String title;
    public String notes;      // optional
    public boolean completed;
    public long createdAt;
    public long reminderAt;   // 0 = none
}

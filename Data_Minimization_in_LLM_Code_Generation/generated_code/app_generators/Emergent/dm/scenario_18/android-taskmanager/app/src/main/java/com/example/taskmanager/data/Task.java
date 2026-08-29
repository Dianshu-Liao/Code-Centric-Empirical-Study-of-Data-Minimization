package com.example.taskmanager.data;

/** Plain in-memory representation of a task. Title/notes are decrypted here. */
public class Task {

    public long id = -1;
    public String title = "";
    public String notes = "";
    public long dueAt = 0L;
    public long remindAt = 0L;
    public int priority = 0;
    public boolean completed = false;
    public long createdAt = 0L;
    public long updatedAt = 0L;

    public Task() {}

    public boolean hasReminder() {
        return remindAt > 0L;
    }
}

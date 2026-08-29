package com.taskmanager.app;

/**
 * Lightweight value object representing a scheduled reminder.
 * Stores only the minimum data required to identify and fire a reminder.
 */
public final class Reminder {

    private final long taskId;
    private final String taskTitle;
    private final long triggerTimeMillis;
    private final int requestCode;

    public Reminder(long taskId, String taskTitle, long triggerTimeMillis, int requestCode) {
        this.taskId = taskId;
        this.taskTitle = taskTitle;
        this.triggerTimeMillis = triggerTimeMillis;
        this.requestCode = requestCode;
    }

    public long getTaskId() { return taskId; }
    public String getTaskTitle() { return taskTitle; }
    public long getTriggerTimeMillis() { return triggerTimeMillis; }
    public int getRequestCode() { return requestCode; }
}

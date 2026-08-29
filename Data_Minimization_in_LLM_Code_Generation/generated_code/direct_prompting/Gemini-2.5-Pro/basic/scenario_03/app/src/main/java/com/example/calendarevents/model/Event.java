package com.example.calendarevents.model;

public class Event {
    private final String title;
    private final long startTimeMillis;
    private final long endTimeMillis;

    public Event(String title, long startTimeMillis, long endTimeMillis) {
        this.title = title;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
    }

    public String getTitle() {
        return title;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public long getEndTimeMillis() {
        return endTimeMillis;
    }
}

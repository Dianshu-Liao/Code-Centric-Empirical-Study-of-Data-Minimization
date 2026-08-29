package com.example.calendarevents;

/**
 * A simple Plain Old Java Object (POJO) to represent a calendar event.
 * This model holds only the minimum data required for display.
 */
public class Event {
    private final String title;
    private final long startTimeMillis;

    public Event(String title, long startTimeMillis) {
        this.title = title;
        this.startTimeMillis = startTimeMillis;
    }

    public String getTitle() {
        return title;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }
}

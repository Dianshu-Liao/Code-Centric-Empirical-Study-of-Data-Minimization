package com.example;

public class CalendarEvent {
    private final String title;
    private final long startTimeMillis;
    private final String location;

    public CalendarEvent(String title, long startTimeMillis, String location) {
        this.title = title != null ? title : "Untitled Event";
        this.startTimeMillis = startTimeMillis;
        this.location = location != null ? location : "";
    }

    public String getTitle() {
        return title;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public String getLocation() {
        return location;
    }
}

package com.example.calendarreminderimporter.model;

public class ReminderEvent {
    private final long eventId;
    private final String title;
    private final long startMillis;
    private final String location;
    private final int minutesBefore;

    public ReminderEvent(long eventId, String title, long startMillis, String location, int minutesBefore) {
        this.eventId = eventId;
        this.title = title;
        this.startMillis = startMillis;
        this.location = location;
        this.minutesBefore = minutesBefore;
    }

    public long getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public long getStartMillis() {
        return startMillis;
    }

    public String getLocation() {
        return location;
    }

    public int getMinutesBefore() {
        return minutesBefore;
    }
}

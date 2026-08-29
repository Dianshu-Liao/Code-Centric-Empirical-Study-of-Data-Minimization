package com.example.calendarreminder;

public class CalendarEvent {
    private final long eventId;
    private final String title;
    private final long startMillis;
    private final long endMillis;
    private final String location;
    private final String description;
    private final int reminderMinutes;

    public CalendarEvent(
            long eventId,
            String title,
            long startMillis,
            long endMillis,
            String location,
            String description,
            int reminderMinutes
    ) {
        this.eventId = eventId;
        this.title = title;
        this.startMillis = startMillis;
        this.endMillis = endMillis;
        this.location = location;
        this.description = description;
        this.reminderMinutes = reminderMinutes;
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

    public long getEndMillis() {
        return endMillis;
    }

    public String getLocation() {
        return location;
    }

    public String getDescription() {
        return description;
    }

    public int getReminderMinutes() {
        return reminderMinutes;
    }
}

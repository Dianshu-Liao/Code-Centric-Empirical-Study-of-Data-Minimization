package com.example.calendarreminders;

public class CalendarEvent {
    public final long id;
    public final String title;
    public final long startMillis;
    public final long endMillis;
    public final boolean allDay;
    public final String location;

    public CalendarEvent(long id, String title, long startMillis, long endMillis, boolean allDay, String location) {
        this.id = id;
        this.title = title;
        this.startMillis = startMillis;
        this.endMillis = endMillis;
        this.allDay = allDay;
        this.location = location;
    }
}

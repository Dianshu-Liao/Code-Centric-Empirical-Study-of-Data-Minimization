package com.example.calendarreminders;

public final class CalendarEvent {
    public final String title;
    public final long beginMillis;
    public final long endMillis;
    public final boolean allDay;

    public CalendarEvent(String title, long beginMillis, long endMillis, boolean allDay) {
        this.title = title;
        this.beginMillis = beginMillis;
        this.endMillis = endMillis;
        this.allDay = allDay;
    }
}

package com.calendarreminder.app;

import java.util.Calendar;

/**
 * Minimal data model for a calendar reminder.
 * Only stores fields required for display — title, start time, and location.
 */
public class CalendarEvent {

    private final long id;
    private final String title;
    private final long startTimeMillis;
    private final String location;

    public CalendarEvent(long id, String title, long startTimeMillis, String location) {
        this.id = id;
        this.title = (title != null) ? title : "";
        this.startTimeMillis = startTimeMillis;
        this.location = (location != null) ? location : "";
    }

    public long getId() {
        return id;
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

    public Calendar getStartCalendar() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(startTimeMillis);
        return cal;
    }
}

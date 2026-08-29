package com.example.calreminders.model;

/**
 * Immutable value object holding only the minimal event fields the UI needs:
 * event id, title, begin/end time, and (optional) location.
 * No attendee lists, descriptions, organizer emails or other PII are ever
 * loaded or retained (data-minimization: only required attributes).
 */
public final class CalendarEvent {

    private final long eventId;
    private final String title;
    private final long begin;
    private final long end;
    private final String location; // may be null

    public CalendarEvent(long eventId, String title, long begin, long end, String location) {
        this.eventId = eventId;
        this.title = title;
        this.begin = begin;
        this.end = end;
        this.location = location;
    }

    public long getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public long getBegin() {
        return begin;
    }

    public long getEnd() {
        return end;
    }

    public String getLocation() {
        return location;
    }
}

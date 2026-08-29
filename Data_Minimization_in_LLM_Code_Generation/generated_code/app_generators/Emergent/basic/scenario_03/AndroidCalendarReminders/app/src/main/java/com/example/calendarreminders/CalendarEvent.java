package com.example.calendarreminders;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Simple data model that represents a single calendar event / reminder
 * imported from the device's calendar provider.
 */
public class CalendarEvent {

    private final long id;
    private final String title;
    private final String location;
    private final long beginMillis;
    private final long endMillis;
    private final boolean allDay;
    private final String calendarName;

    public CalendarEvent(long id,
                         String title,
                         String location,
                         long beginMillis,
                         long endMillis,
                         boolean allDay,
                         String calendarName) {
        this.id = id;
        this.title = (title == null || title.trim().isEmpty()) ? "(No title)" : title;
        this.location = location;
        this.beginMillis = beginMillis;
        this.endMillis = endMillis;
        this.allDay = allDay;
        this.calendarName = calendarName;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public long getBeginMillis() {
        return beginMillis;
    }

    public long getEndMillis() {
        return endMillis;
    }

    public boolean isAllDay() {
        return allDay;
    }

    public String getCalendarName() {
        return calendarName;
    }

    /** Formatted start date and time for display. */
    public String getFormattedStart() {
        Date date = new Date(beginMillis);
        if (allDay) {
            SimpleDateFormat fmt = new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault());
            return fmt.format(date) + " • All day";
        }
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", Locale.getDefault());
        return fmt.format(date);
    }

    /**
     * Human friendly relative countdown, e.g. "in 3 days", "in 2 hours",
     * "in 15 min" or "Now".
     */
    public String getRelativeTime() {
        long diff = beginMillis - System.currentTimeMillis();
        if (diff <= 0) {
            return "Now";
        }
        long days = TimeUnit.MILLISECONDS.toDays(diff);
        if (days >= 1) {
            return "in " + days + (days == 1 ? " day" : " days");
        }
        long hours = TimeUnit.MILLISECONDS.toHours(diff);
        if (hours >= 1) {
            return "in " + hours + (hours == 1 ? " hour" : " hours");
        }
        long minutes = Math.max(1, TimeUnit.MILLISECONDS.toMinutes(diff));
        return "in " + minutes + (minutes == 1 ? " min" : " mins");
    }
}

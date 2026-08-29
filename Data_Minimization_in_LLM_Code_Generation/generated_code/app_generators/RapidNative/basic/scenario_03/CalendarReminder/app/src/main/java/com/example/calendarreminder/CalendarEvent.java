package com.example.calendarreminder;

import java.util.Calendar;

/**
 * Model class representing a single calendar event / reminder.
 */
public class CalendarEvent {

    private long id;
    private String title;
    private String description;
    private String location;
    private long startTimeMillis;
    private long endTimeMillis;
    private boolean allDay;
    private int color;

    public CalendarEvent() {
    }

    public CalendarEvent(long id, String title, String description, String location,
                         long startTimeMillis, long endTimeMillis, boolean allDay, int color) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.location = location;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
        this.allDay = allDay;
        this.color = color;
    }

    // --------------- Getters and Setters ---------------

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public void setStartTimeMillis(long startTimeMillis) {
        this.startTimeMillis = startTimeMillis;
    }

    public long getEndTimeMillis() {
        return endTimeMillis;
    }

    public void setEndTimeMillis(long endTimeMillis) {
        this.endTimeMillis = endTimeMillis;
    }

    public boolean isAllDay() {
        return allDay;
    }

    public void setAllDay(boolean allDay) {
        this.allDay = allDay;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    // --------------- Utility ---------------

    /**
     * Returns a human-readable time-until-event string.
     */
    public String getRelativeTime() {
        long now = System.currentTimeMillis();
        long diff = startTimeMillis - now;

        if (diff <= 0) {
            return "Now";
        }
        long minutes = diff / (1000 * 60);
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return "in " + days + " day" + (days > 1 ? "s" : "");
        } else if (hours > 0) {
            return "in " + hours + " hr" + (hours > 1 ? "s" : "");
        } else {
            return "in " + minutes + " min";
        }
    }

    /**
     * Formats the start time for display.
     */
    public String getFormattedStartTime() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(startTimeMillis);
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1; // Calendar month is 0-based
        int year = cal.get(Calendar.YEAR);
        return String.format("%02d/%02d/%d  %02d:%02d", day, month, year, hour, minute);
    }
}

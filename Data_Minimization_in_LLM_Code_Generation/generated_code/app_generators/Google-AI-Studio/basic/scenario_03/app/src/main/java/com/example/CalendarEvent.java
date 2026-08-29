package com.example;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CalendarEvent implements Serializable {
    private long id;
    private String title;
    private String description;
    private String location;
    private long startTimeMillis;
    private long endTimeMillis;
    private boolean isReminder;
    private String calendarName;
    private int reminderMinutesBefore;

    public CalendarEvent() {
        this.id = System.currentTimeMillis();
        this.reminderMinutesBefore = 15;
    }

    public CalendarEvent(long id, String title, String description, String location, 
                         long startTimeMillis, long endTimeMillis, boolean isReminder, 
                         String calendarName) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.location = location;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
        this.isReminder = isReminder;
        this.calendarName = calendarName;
        this.reminderMinutesBefore = 15;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title != null ? title : "Untitled Event";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location != null ? location : "";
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

    public boolean isReminder() {
        return isReminder;
    }

    public void setReminder(boolean reminder) {
        isReminder = reminder;
    }

    public String getCalendarName() {
        return calendarName != null ? calendarName : "Default Calendar";
    }

    public void setCalendarName(String calendarName) {
        this.calendarName = calendarName;
    }

    public int getReminderMinutesBefore() {
        return reminderMinutesBefore;
    }

    public void setReminderMinutesBefore(int reminderMinutesBefore) {
        this.reminderMinutesBefore = reminderMinutesBefore;
    }

    public boolean isUpcoming() {
        return startTimeMillis > System.currentTimeMillis();
    }

    public boolean isToday() {
        long now = System.currentTimeMillis();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        return fmt.format(new Date(startTimeMillis)).equals(fmt.format(new Date(now)));
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault());
        return sdf.format(new Date(startTimeMillis));
    }

    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        String startStr = sdf.format(new Date(startTimeMillis));
        if (endTimeMillis > startTimeMillis) {
            String endStr = sdf.format(new Date(endTimeMillis));
            return startStr + " - " + endStr;
        }
        return startStr;
    }
}

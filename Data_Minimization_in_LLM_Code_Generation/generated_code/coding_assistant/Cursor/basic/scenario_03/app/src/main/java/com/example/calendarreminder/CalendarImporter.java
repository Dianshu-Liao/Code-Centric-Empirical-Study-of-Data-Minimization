package com.example.calendarreminder;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarImporter {
    private static final String[] EVENT_PROJECTION = new String[]{
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DELETED
    };

    private static final int IDX_EVENT_ID = 0;
    private static final int IDX_TITLE = 1;
    private static final int IDX_DTSTART = 2;
    private static final int IDX_DTEND = 3;
    private static final int IDX_LOCATION = 4;
    private static final int IDX_DESCRIPTION = 5;
    private static final int IDX_DELETED = 6;

    private static final String[] REMINDER_PROJECTION = new String[]{
            CalendarContract.Reminders.EVENT_ID,
            CalendarContract.Reminders.MINUTES
    };

    private static final int IDX_REMINDER_EVENT_ID = 0;
    private static final int IDX_REMINDER_MINUTES = 1;

    public List<CalendarEvent> importUpcomingEvents(Context context, int daysAhead, int maxResults) {
        long now = System.currentTimeMillis();
        long horizon = now + daysAhead * 24L * 60L * 60L * 1000L;

        Map<Long, Integer> reminderMap = readReminderMap(context.getContentResolver());
        List<CalendarEvent> result = new ArrayList<>();

        String selection = CalendarContract.Events.DTSTART + " >= ? AND "
                + CalendarContract.Events.DTSTART + " <= ? AND "
                + CalendarContract.Events.DELETED + " = 0";
        String[] selectionArgs = new String[]{String.valueOf(now), String.valueOf(horizon)};
        String sortOrder = CalendarContract.Events.DTSTART + " ASC";

        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    CalendarContract.Events.CONTENT_URI,
                    EVENT_PROJECTION,
                    selection,
                    selectionArgs,
                    sortOrder
            );

            if (cursor == null) {
                return Collections.emptyList();
            }

            while (cursor.moveToNext()) {
                if (cursor.getInt(IDX_DELETED) == 1) {
                    continue;
                }

                long eventId = cursor.getLong(IDX_EVENT_ID);
                String title = safeString(cursor.getString(IDX_TITLE), "(No Title)");
                long start = cursor.getLong(IDX_DTSTART);
                long end = cursor.getLong(IDX_DTEND);
                String location = safeString(cursor.getString(IDX_LOCATION), "");
                String description = safeString(cursor.getString(IDX_DESCRIPTION), "");
                int reminderMinutes = reminderMap.containsKey(eventId) ? reminderMap.get(eventId) : -1;

                result.add(new CalendarEvent(
                        eventId,
                        title,
                        start,
                        end,
                        location,
                        description,
                        reminderMinutes
                ));
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        result.sort(Comparator.comparingLong(CalendarEvent::getStartMillis));

        if (result.size() > maxResults) {
            return new ArrayList<>(result.subList(0, maxResults));
        }
        return result;
    }

    private Map<Long, Integer> readReminderMap(ContentResolver resolver) {
        Map<Long, Integer> reminderMap = new HashMap<>();
        Cursor cursor = null;
        try {
            cursor = resolver.query(
                    CalendarContract.Reminders.CONTENT_URI,
                    REMINDER_PROJECTION,
                    null,
                    null,
                    null
            );

            if (cursor == null) {
                return reminderMap;
            }

            while (cursor.moveToNext()) {
                long eventId = cursor.getLong(IDX_REMINDER_EVENT_ID);
                int minutes = cursor.getInt(IDX_REMINDER_MINUTES);
                Integer existing = reminderMap.get(eventId);
                if (existing == null || minutes < existing) {
                    reminderMap.put(eventId, minutes);
                }
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return reminderMap;
    }

    private String safeString(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value;
    }
}

package com.example.calendarreminderimporter.data;

import android.content.ContentResolver;
import android.database.Cursor;
import android.provider.CalendarContract;

import com.example.calendarreminderimporter.model.ReminderEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventRepository {
    private static final int MAX_RESULTS = 100;

    public List<ReminderEvent> loadUpcomingReminderEvents(ContentResolver contentResolver, long nowMillis) {
        Map<Long, Integer> reminderMinutesByEventId = loadReminderMinutes(contentResolver);
        if (reminderMinutesByEventId.isEmpty()) {
            return new ArrayList<>();
        }

        String[] projection = new String[]{
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.EVENT_LOCATION
        };

        String selection = CalendarContract.Events._ID + " IN (" + buildInArgsPlaceholders(reminderMinutesByEventId.size()) + ")"
                + " AND " + CalendarContract.Events.DTSTART + " >= ?"
                + " AND " + CalendarContract.Events.DELETED + " = 0";

        String[] selectionArgs = new String[reminderMinutesByEventId.size() + 1];
        int i = 0;
        for (Long eventId : reminderMinutesByEventId.keySet()) {
            selectionArgs[i++] = String.valueOf(eventId);
        }
        selectionArgs[i] = String.valueOf(nowMillis);

        String sortOrder = CalendarContract.Events.DTSTART + " ASC LIMIT " + MAX_RESULTS;

        List<ReminderEvent> result = new ArrayList<>();
        Cursor cursor = contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
        );

        if (cursor == null) {
            return result;
        }

        try {
            int idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID);
            int titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE);
            int dtStartIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART);
            int locationIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION);

            while (cursor.moveToNext()) {
                long eventId = cursor.getLong(idIdx);
                String title = cursor.getString(titleIdx);
                long startMillis = cursor.getLong(dtStartIdx);
                String location = cursor.getString(locationIdx);
                int reminderMinutes = reminderMinutesByEventId.getOrDefault(eventId, 0);
                result.add(new ReminderEvent(
                        eventId,
                        safeString(title, "(No title)"),
                        startMillis,
                        safeString(location, ""),
                        reminderMinutes
                ));
            }
        } finally {
            cursor.close();
        }

        return result;
    }

    private Map<Long, Integer> loadReminderMinutes(ContentResolver contentResolver) {
        String[] projection = new String[]{
                CalendarContract.Reminders.EVENT_ID,
                CalendarContract.Reminders.MINUTES
        };

        // METHOD_DEFAULT is enough for this feature; avoid loading all reminder methods.
        String selection = CalendarContract.Reminders.METHOD + " = ?";
        String[] selectionArgs = new String[]{String.valueOf(CalendarContract.Reminders.METHOD_DEFAULT)};

        Cursor cursor = contentResolver.query(
                CalendarContract.Reminders.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
        );

        Map<Long, Integer> eventToMinReminder = new HashMap<>();
        if (cursor == null) {
            return eventToMinReminder;
        }

        try {
            int eventIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Reminders.EVENT_ID);
            int minutesIdx = cursor.getColumnIndexOrThrow(CalendarContract.Reminders.MINUTES);

            while (cursor.moveToNext()) {
                long eventId = cursor.getLong(eventIdIdx);
                int minutes = cursor.getInt(minutesIdx);
                Integer existing = eventToMinReminder.get(eventId);
                if (existing == null || minutes < existing) {
                    eventToMinReminder.put(eventId, Math.max(minutes, 0));
                }
            }
        } finally {
            cursor.close();
        }
        return eventToMinReminder;
    }

    private String buildInArgsPlaceholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("?");
        }
        return sb.toString();
    }

    private String safeString(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }
}

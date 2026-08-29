package com.example.calendarreminder;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Helper class that reads calendar events from the device's Calendar Provider.
 * Queries the Instances table for upcoming events within a configurable window.
 */
public class CalendarHelper {

    /**
     * How many days ahead to look for upcoming events.
     */
    private static final int LOOK_AHEAD_DAYS = 30;

    /**
     * Maximum number of events to return.
     */
    private static final int MAX_EVENTS = 100;

    /**
     * Projection columns for the calendar instances query.
     */
    private static final String[] INSTANCE_PROJECTION = {
            CalendarContract.Instances._ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_COLOR,
    };

    // Column indices (must match the projection order above)
    private static final int COL_ID             = 0;
    private static final int COL_EVENT_ID       = 1;
    private static final int COL_TITLE          = 2;
    private static final int COL_DESCRIPTION    = 3;
    private static final int COL_LOCATION       = 4;
    private static final int COL_BEGIN          = 5;
    private static final int COL_END            = 6;
    private static final int COL_ALL_DAY        = 7;
    private static final int COL_COLOR          = 8;

    private final Context context;

    public CalendarHelper(Context context) {
        this.context = context;
    }

    /**
     * Loads upcoming calendar events from now until LOOK_AHEAD_DAYS days in the future.
     *
     * @return sorted list of upcoming CalendarEvent objects (ascending by start time).
     */
    public List<CalendarEvent> getUpcomingEvents() {
        List<CalendarEvent> events = new ArrayList<>();

        ContentResolver contentResolver = context.getContentResolver();

        // Build the time window: now → now + N days
        Calendar now = Calendar.getInstance();
        long startMillis = now.getTimeInMillis();

        now.add(Calendar.DAY_OF_YEAR, LOOK_AHEAD_DAYS);
        long endMillis = now.getTimeInMillis();

        // The Instances table is a virtual table that MUST be queried via this URI builder.
        Uri.Builder uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uriBuilder, startMillis);
        ContentUris.appendId(uriBuilder, endMillis);
        Uri uri = uriBuilder.build();

        // Sort by start time ascending
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC";

        Cursor cursor = null;
        try {
            cursor = contentResolver.query(uri, INSTANCE_PROJECTION, null, null, sortOrder);

            if (cursor != null && cursor.moveToFirst()) {
                int count = 0;
                do {
                    CalendarEvent event = new CalendarEvent();
                    event.setId(cursor.getLong(COL_ID));
                    // Use EVENT_ID for equality comparisons; _ID is the instance row id
                    event.setTitle(cursor.getString(COL_TITLE));
                    event.setDescription(cursor.getString(COL_DESCRIPTION));
                    event.setLocation(cursor.getString(COL_LOCATION));
                    event.setStartTimeMillis(cursor.getLong(COL_BEGIN));
                    event.setEndTimeMillis(cursor.getLong(COL_END));
                    event.setAllDay(cursor.getInt(COL_ALL_DAY) != 0);
                    event.setColor(cursor.getInt(COL_COLOR));

                    events.add(event);
                    count++;
                } while (cursor.moveToNext() && count < MAX_EVENTS);
            }
        } catch (SecurityException e) {
            // Permission not granted — handled by the caller
            e.printStackTrace();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return events;
    }

    /**
     * Convenience check: does the app hold read-calendar permission?
     */
    public static boolean hasPermission(Context context) {
        return context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
}

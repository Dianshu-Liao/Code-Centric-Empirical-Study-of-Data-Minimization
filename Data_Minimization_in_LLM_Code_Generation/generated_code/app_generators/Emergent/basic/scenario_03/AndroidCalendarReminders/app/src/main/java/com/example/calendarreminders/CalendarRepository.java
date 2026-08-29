package com.example.calendarreminders;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Reads (imports) events from the device's Calendar Provider using the
 * {@link CalendarContract.Instances} table so that recurring events are
 * expanded into concrete upcoming occurrences.
 */
public class CalendarRepository {

    /** How far into the future we look for upcoming reminders. */
    private static final long WINDOW_DAYS = 30;

    private static final String[] INSTANCE_PROJECTION = new String[]{
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME
    };

    private static final int IDX_EVENT_ID = 0;
    private static final int IDX_TITLE = 1;
    private static final int IDX_LOCATION = 2;
    private static final int IDX_BEGIN = 3;
    private static final int IDX_END = 4;
    private static final int IDX_ALL_DAY = 5;
    private static final int IDX_CAL_NAME = 6;

    private final Context context;

    public CalendarRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Imports upcoming events between now and {@link #WINDOW_DAYS} in the
     * future, ordered by their start time.
     *
     * @return an ordered list of upcoming {@link CalendarEvent} reminders.
     */
    public List<CalendarEvent> getUpcomingEvents() {
        List<CalendarEvent> events = new ArrayList<>();

        long start = System.currentTimeMillis();
        long end = start + TimeUnit.DAYS.toMillis(WINDOW_DAYS);

        // Instances query requires begin/end appended to the content URI.
        Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        builder.appendPath(String.valueOf(start));
        builder.appendPath(String.valueOf(end));
        Uri uri = builder.build();

        ContentResolver resolver = context.getContentResolver();
        Cursor cursor = null;
        try {
            cursor = resolver.query(
                    uri,
                    INSTANCE_PROJECTION,
                    null,
                    null,
                    CalendarContract.Instances.BEGIN + " ASC");

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(IDX_EVENT_ID);
                    String title = cursor.getString(IDX_TITLE);
                    String location = cursor.getString(IDX_LOCATION);
                    long begin = cursor.getLong(IDX_BEGIN);
                    long eventEnd = cursor.getLong(IDX_END);
                    boolean allDay = cursor.getInt(IDX_ALL_DAY) == 1;
                    String calName = cursor.getString(IDX_CAL_NAME);

                    events.add(new CalendarEvent(
                            id, title, location, begin, eventEnd, allDay, calName));
                }
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return events;
    }
}

package com.example;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository adhering to Data Minimization Compliance:
 * - Uses explicit column projections to avoid fetching unwanted fields.
 * - Enforces selection clauses to retrieve only upcoming non-deleted events.
 * - Bounds result size with LIMIT to avoid retrieving full tables.
 * - Guards log outputs using BuildConfig.DEBUG / Log.isLoggable and redacts PII.
 */
public class CalendarRepository {
    private static final String TAG = "CalendarRepository";
    private static final int MAX_RESULT_LIMIT = 50;

    // Explicit projection map to restrict retrieved attributes
    private static final String[] PROJECTION = new String[]{
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.EVENT_LOCATION
    };

    private final Context context;

    public CalendarRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<CalendarEvent> fetchUpcomingReminders() {
        List<CalendarEvent> events = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        long now = System.currentTimeMillis();
        Uri uri = CalendarContract.Events.CONTENT_URI;

        // Bounded selection predicate: upcoming events only, non-deleted
        String selection = CalendarContract.Events.DTSTART + " >= ? AND " +
                CalendarContract.Events.DELETED + " = 0";
        String[] selectionArgs = new String[]{String.valueOf(now)};

        // Sort by starting time ascending, limited to MAX_RESULT_LIMIT
        String sortOrder = CalendarContract.Events.DTSTART + " ASC LIMIT " + MAX_RESULT_LIMIT;

        try (Cursor cursor = resolver.query(uri, PROJECTION, selection, selectionArgs, sortOrder)) {
            if (cursor != null) {
                int titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE);
                int startIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART);
                int locationIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION);

                while (cursor.moveToNext()) {
                    String title = cursor.getString(titleIdx);
                    long dtStart = cursor.getLong(startIdx);
                    String location = cursor.getString(locationIdx);

                    events.add(new CalendarEvent(title, dtStart, location));
                }
            }
        } catch (SecurityException e) {
            if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "SecurityException: READ_CALENDAR permission missing or revoked.");
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Error querying calendar content provider.");
            }
        }

        if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.INFO)) {
            Log.i(TAG, "Fetched " + events.size() + " calendar event reminders.");
        }

        return events;
    }
}

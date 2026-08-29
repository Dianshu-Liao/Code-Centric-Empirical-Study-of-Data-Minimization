package com.calendarreminder.app;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.CalendarContract;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Helper for querying the system Calendar ContentProvider with data-minimization
 * practices: explicit projection, row-level predicates via selection clauses,
 * bounded result size via LIMIT, and strict query enforcement.
 *
 * No raw PII (attendees, description, organizer) is read from calendar events.
 */
public final class CalendarHelper {

    private static final String TAG = "CalendarHelper";

    // --- Explicit projection: only columns strictly needed for display ---
    private static final String[] PROJECTION = {
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.EVENT_LOCATION,
    };

    // Column indices (populated after cursor validation)
    private static final int COL_ID     = 0;
    private static final int COL_TITLE  = 1;
    private static final int COL_START  = 2;
    private static final int COL_LOCATION = 3;

    // Maximum number of upcoming events to retrieve
    private static final int MAX_EVENTS = 50;

    // Look-ahead window: events starting within 7 days from now
    private static final long LOOKAHEAD_MS = 7L * 24 * 60 * 60 * 1000;

    private CalendarHelper() {
        // utility class — no instantiation
    }

    /**
     * Queries upcoming calendar events using explicit projection and selection
     * clauses. Only future events within the look-ahead window are retrieved.
     *
     * @param context Application context (non-null)
     * @return List of upcoming CalendarEvent objects, never null
     */
    @NonNull
    public static List<CalendarEvent> queryUpcomingEvents(@NonNull Context context) {
        List<CalendarEvent> events = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        // Build the URI for event instances (expanded recurring events)
        Uri uri = CalendarContract.Instances.CONTENT_URI;

        // Time window: [now, now + LOOKAHEAD_MS]
        long now = System.currentTimeMillis();
        long end = now + LOOKAHEAD_MS;

        // Selection clause restricts rows to the relevant time window
        String selection = CalendarContract.Instances.BEGIN + " >= ? AND "
                         + CalendarContract.Instances.BEGIN + " <= ?";
        String[] selectionArgs = { String.valueOf(now), String.valueOf(end) };

        // Sort by ascending start time; limit to bound result size
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC LIMIT " + MAX_EVENTS;

        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, PROJECTION, selection, selectionArgs, sortOrder);

            if (cursor == null || cursor.getCount() == 0) {
                debugLog("No upcoming calendar events found in window.");
                return events;
            }

            while (cursor.moveToNext()) {
                long id = cursor.getLong(COL_ID);
                String title = cursor.getString(COL_TITLE);
                long startMillis = cursor.getLong(COL_START);
                String location = cursor.getString(COL_LOCATION);

                events.add(new CalendarEvent(id, title, startMillis, location));
            }

            debugLog("Retrieved " + events.size() + " upcoming event(s).");
        } catch (SecurityException e) {
            // Permission denied — caller should handle gracefully
            debugLog("Calendar permission denied: " + e.getMessage());
        } catch (Exception e) {
            debugLog("Error querying calendar: " + e.getMessage());
        } finally {
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        }

        return events;
    }

    /**
     * Guarded logging: only emitted in debug builds.
     * Never logs raw user input or device identifiers.
     */
    private static void debugLog(@NonNull String message) {
        if (BuildConfig.DEBUG_LOG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }
}

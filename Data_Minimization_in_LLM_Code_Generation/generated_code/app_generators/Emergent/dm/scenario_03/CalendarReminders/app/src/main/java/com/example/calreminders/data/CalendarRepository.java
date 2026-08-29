package com.example.calreminders.data;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import com.example.calreminders.model.CalendarEvent;
import com.example.calreminders.util.SecureLog;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads upcoming events from the system Calendar {@code ContentProvider}.
 *
 * Data-minimization applied to the system provider query:
 *   - EXPLICIT projection: only the five columns actually rendered are
 *     requested (never {@code SELECT *} / null projection).
 *   - ROW-LEVEL predicate: a selection clause restricts results to events that
 *     begin at or after "now".
 *   - BOUNDED range: the {@link CalendarContract.Instances} URI is built with an
 *     explicit [now, now + window] time window so the provider cannot expand
 *     the result to the full history.
 *   - RESULT SIZE BOUND: a {@code LIMIT} is appended to cap the number of rows.
 */
public final class CalendarRepository {

    // Explicit column whitelist for the system provider.
    private static final String[] INSTANCE_PROJECTION = new String[]{
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION
    };

    private static final int IDX_EVENT_ID = 0;
    private static final int IDX_TITLE = 1;
    private static final int IDX_BEGIN = 2;
    private static final int IDX_END = 3;
    private static final int IDX_LOCATION = 4;

    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    /**
     * @param windowDays how many days ahead to import
     * @param limit      maximum number of instances to return
     */
    public List<CalendarEvent> loadUpcoming(Context context, int windowDays, int limit) {
        List<CalendarEvent> events = new ArrayList<>();

        long now = System.currentTimeMillis();
        long end = now + (windowDays * DAY_MS);

        // Bounded time window baked into the Instances URI.
        Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(builder, now);
        ContentUris.appendId(builder, end);
        Uri uri = builder.build();

        // Row-level predicate + explicit result-size bound.
        String selection = CalendarContract.Instances.BEGIN + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(now)};
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC LIMIT " + limit;

        try (Cursor cursor = context.getContentResolver().query(
                uri, INSTANCE_PROJECTION, selection, selectionArgs, sortOrder)) {

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long eventId = cursor.getLong(IDX_EVENT_ID);
                    String title = cursor.isNull(IDX_TITLE) ? "(No title)" : cursor.getString(IDX_TITLE);
                    long begin = cursor.getLong(IDX_BEGIN);
                    long eventEnd = cursor.getLong(IDX_END);
                    String location = cursor.isNull(IDX_LOCATION) ? null : cursor.getString(IDX_LOCATION);

                    events.add(new CalendarEvent(eventId, title, begin, eventEnd, location));
                }
            }
        } catch (Exception e) {
            // Never log raw event data; only a coarse, non-sensitive message.
            SecureLog.e("Failed to query calendar instances", e);
        }

        SecureLog.d("Imported upcoming events count=" + events.size());
        return events;
    }
}

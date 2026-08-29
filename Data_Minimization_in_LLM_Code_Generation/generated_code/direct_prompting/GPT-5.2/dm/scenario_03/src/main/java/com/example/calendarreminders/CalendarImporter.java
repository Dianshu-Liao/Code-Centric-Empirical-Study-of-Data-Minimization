package com.example.calendarreminders;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CalendarImporter {

    private CalendarImporter() {}

    /**
     * Data minimization:
     * - Explicit projection (only required columns).
     * - Selection restricts to upcoming events only.
     * - LIMIT bounds result size.
     * - No storage; results are displayed only in-memory.
     */
    @NonNull
    public static List<CalendarEvent> queryUpcomingEvents(
            @NonNull ContentResolver resolver,
            int limit,
            int withinMinutes
    ) {
        long now = System.currentTimeMillis();
        long end = now + withinMinutes * 60L * 1000L;

        Uri uri = CalendarContract.Instances.CONTENT_URI
                .buildUpon()
                .appendPath(Long.toString(now))
                .appendPath(Long.toString(end))
                .build();

        String[] projection = new String[] {
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY
        };

        // Restrict rows: only instances that start within the window.
        String selection = CalendarContract.Instances.BEGIN + ">=? AND " +
                CalendarContract.Instances.BEGIN + "<=?";

        String[] selectionArgs = new String[] {
                Long.toString(now),
                Long.toString(end)
        };

        // Bound size with LIMIT. (Supported by Calendar provider on Android; if not, we still cap in code.)
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC LIMIT " + Math.max(1, limit);

        List<CalendarEvent> out = new ArrayList<>(Math.min(limit, 32));

        try (Cursor c = resolver.query(uri, projection, selection, selectionArgs, sortOrder)) {
            if (c == null) return out;

            int idxTitle = c.getColumnIndex(CalendarContract.Instances.TITLE);
            int idxBegin = c.getColumnIndex(CalendarContract.Instances.BEGIN);
            int idxEnd = c.getColumnIndex(CalendarContract.Instances.END);
            int idxAllDay = c.getColumnIndex(CalendarContract.Instances.ALL_DAY);

            while (c.moveToNext() && out.size() < limit) {
                String title = (idxTitle >= 0) ? c.getString(idxTitle) : null;
                long begin = (idxBegin >= 0) ? c.getLong(idxBegin) : 0L;
                long endMs = (idxEnd >= 0) ? c.getLong(idxEnd) : 0L;
                boolean allDay = (idxAllDay >= 0) && (c.getInt(idxAllDay) == 1);

                if (title == null || title.trim().isEmpty()) {
                    title = "(No title)";
                }

                out.add(new CalendarEvent(title, begin, endMs, allDay));
            }
        }

        return out;
    }
}

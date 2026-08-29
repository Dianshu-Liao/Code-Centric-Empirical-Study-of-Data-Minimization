package com.example.calendarreminders;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class CalendarRepository {

    public static List<CalendarEvent> queryUpcomingEvents(Context context, int limit, int daysAhead) {
        long now = System.currentTimeMillis();

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.add(Calendar.DAY_OF_YEAR, Math.max(1, daysAhead));
        long endWindow = cal.getTimeInMillis();

        Uri uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                .appendPath(Long.toString(now))
                .appendPath(Long.toString(endWindow))
                .build();

        String[] projection = new String[]{
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION
        };

        String selection = CalendarContract.Instances.BEGIN + ">=? AND " + CalendarContract.Instances.BEGIN + "<=?";
        String[] selectionArgs = new String[]{String.valueOf(now), String.valueOf(endWindow)};
        String sortOrder = CalendarContract.Instances.BEGIN + " ASC";

        List<CalendarEvent> result = new ArrayList<>();

        try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs, sortOrder)) {
            if (cursor == null) return result;

            int idxId = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID);
            int idxTitle = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE);
            int idxBegin = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN);
            int idxEnd = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END);
            int idxAllDay = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY);
            int idxLoc = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION);

            while (cursor.moveToNext() && result.size() < limit) {
                long id = cursor.getLong(idxId);
                String title = cursor.getString(idxTitle);
                long begin = cursor.getLong(idxBegin);
                long end = cursor.getLong(idxEnd);
                boolean allDay = cursor.getInt(idxAllDay) == 1;
                String location = cursor.getString(idxLoc);

                if (title == null || title.trim().isEmpty()) title = "(No title)";

                // For all-day events, Calendar provider often stores in UTC midnight; keep as-is but format accordingly.
                // If you want local midnight, you could adjust using TimeZone, but keep lightweight.
                result.add(new CalendarEvent(id, title, begin, end, allDay, location));
            }
        }

        return result;
    }
}

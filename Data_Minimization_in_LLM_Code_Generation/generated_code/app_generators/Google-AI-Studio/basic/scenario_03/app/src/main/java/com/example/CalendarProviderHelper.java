package com.example;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TimeZone;

public class CalendarProviderHelper {

    private final Context context;
    private static final List<CalendarEvent> localEventsList = new ArrayList<>();

    public CalendarProviderHelper(Context context) {
        this.context = context;
        if (localEventsList.isEmpty()) {
            loadInitialSampleEvents();
        }
    }

    private void loadInitialSampleEvents() {
        long now = System.currentTimeMillis();
        long hourMillis = 3600000;
        long dayMillis = 86400000;

        CalendarEvent e1 = new CalendarEvent(
                101,
                "Team Sync & Sprint Review",
                "Weekly status check-in with design and engineering teams.",
                "Conference Room A / Google Meet",
                now + (2 * hourMillis),
                now + (3 * hourMillis),
                true,
                "Work Calendar"
        );
        e1.setReminderMinutesBefore(15);

        CalendarEvent e2 = new CalendarEvent(
                102,
                "Project Architecture & Code Review",
                "Review Android module refactoring and Room migration.",
                "Online - Zoom",
                now + (5 * hourMillis),
                now + (6 * hourMillis),
                true,
                "Work Calendar"
        );
        e2.setReminderMinutesBefore(30);

        CalendarEvent e3 = new CalendarEvent(
                103,
                "Dentist Appointment",
                "Regular dental checkup and routine teeth cleaning.",
                "Downtown Medical Building, Suite 300",
                now + dayMillis + (4 * hourMillis),
                now + dayMillis + (5 * hourMillis),
                true,
                "Personal"
        );
        e3.setReminderMinutesBefore(60);

        CalendarEvent e4 = new CalendarEvent(
                104,
                "Birthday Party Celebration",
                "Join Alex's surprise birthday dinner with friends.",
                "Bella Italia Restaurant",
                now + (2 * dayMillis) + (6 * hourMillis),
                now + (2 * dayMillis) + (9 * hourMillis),
                false,
                "Personal"
        );

        CalendarEvent e5 = new CalendarEvent(
                105,
                "Gym & Cardio Session",
                "30 mins treadmill followed by strength workout.",
                "Fitness First Club",
                now + (10 * 60 * 1000), // 10 mins from now
                now + (70 * 60 * 1000),
                true,
                "Personal"
        );
        e5.setReminderMinutesBefore(10);

        localEventsList.add(e1);
        localEventsList.add(e2);
        localEventsList.add(e3);
        localEventsList.add(e4);
        localEventsList.add(e5);
    }

    public List<CalendarEvent> fetchAllEvents(boolean includeDeviceCalendar) {
        List<CalendarEvent> allEvents = new ArrayList<>(localEventsList);

        if (includeDeviceCalendar) {
            try {
                ContentResolver cr = context.getContentResolver();
                String[] projection = new String[]{
                        CalendarContract.Events._ID,
                        CalendarContract.Events.TITLE,
                        CalendarContract.Events.DESCRIPTION,
                        CalendarContract.Events.EVENT_LOCATION,
                        CalendarContract.Events.DTSTART,
                        CalendarContract.Events.DTEND,
                        CalendarContract.Events.HAS_ALARM,
                        CalendarContract.Events.CALENDAR_DISPLAY_NAME
                };

                Cursor cursor = cr.query(
                        CalendarContract.Events.CONTENT_URI,
                        projection,
                        null,
                        null,
                        CalendarContract.Events.DTSTART + " ASC"
                );

                if (cursor != null) {
                    int idCol = cursor.getColumnIndex(CalendarContract.Events._ID);
                    int titleCol = cursor.getColumnIndex(CalendarContract.Events.TITLE);
                    int descCol = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION);
                    int locCol = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION);
                    int startCol = cursor.getColumnIndex(CalendarContract.Events.DTSTART);
                    int endCol = cursor.getColumnIndex(CalendarContract.Events.DTEND);
                    int alarmCol = cursor.getColumnIndex(CalendarContract.Events.HAS_ALARM);
                    int calCol = cursor.getColumnIndex(CalendarContract.Events.CALENDAR_DISPLAY_NAME);

                    while (cursor.moveToNext()) {
                        long id = idCol != -1 ? cursor.getLong(idCol) : System.currentTimeMillis();
                        String title = titleCol != -1 ? cursor.getString(titleCol) : "Calendar Event";
                        String desc = descCol != -1 ? cursor.getString(descCol) : "";
                        String loc = locCol != -1 ? cursor.getString(locCol) : "";
                        long start = startCol != -1 ? cursor.getLong(startCol) : System.currentTimeMillis();
                        long end = endCol != -1 ? cursor.getLong(endCol) : start + 3600000;
                        boolean hasAlarm = alarmCol != -1 && cursor.getInt(alarmCol) == 1;
                        String calName = calCol != -1 ? cursor.getString(calCol) : "Device Calendar";

                        if (title != null && !title.isEmpty()) {
                            CalendarEvent event = new CalendarEvent(id, title, desc, loc, start, end, hasAlarm, calName);
                            allEvents.add(event);
                        }
                    }
                    cursor.close();
                }
            } catch (SecurityException ignored) {
            } catch (Exception ignored) {
            }
        }

        // Sort by start time ascending
        Collections.sort(allEvents, new Comparator<CalendarEvent>() {
            @Override
            public int compare(CalendarEvent o1, CalendarEvent o2) {
                return Long.compare(o1.getStartTimeMillis(), o2.getStartTimeMillis());
            }
        });

        return allEvents;
    }

    public void addEvent(CalendarEvent event) {
        localEventsList.add(event);
        if (event.isReminder()) {
            ReminderNotificationHelper.scheduleReminder(context, event);
        }
    }

    public void importICSEvents(List<CalendarEvent> events) {
        for (CalendarEvent event : events) {
            localEventsList.add(event);
            if (event.isReminder()) {
                ReminderNotificationHelper.scheduleReminder(context, event);
            }
        }
    }

    public boolean removeEvent(long id) {
        for (int i = 0; i < localEventsList.size(); i++) {
            if (localEventsList.get(i).getId() == id) {
                localEventsList.remove(i);
                return true;
            }
        }
        return false;
    }
}

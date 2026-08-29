package com.example;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class ICSParser {

    /**
     * Parses ICS / iCalendar formatted content and returns a list of CalendarEvent objects.
     */
    public static List<CalendarEvent> parseICS(String icsContent) {
        List<CalendarEvent> events = new ArrayList<>();
        if (icsContent == null || icsContent.trim().isEmpty()) {
            return events;
        }

        String[] lines = icsContent.split("\r?\n");
        CalendarEvent currentEvent = null;
        boolean insideVEVENT = false;

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.equalsIgnoreCase("BEGIN:VEVENT")) {
                insideVEVENT = true;
                currentEvent = new CalendarEvent();
                currentEvent.setCalendarName("Imported ICS");
                currentEvent.setReminder(true);
            } else if (trimmed.equalsIgnoreCase("END:VEVENT")) {
                if (insideVEVENT && currentEvent != null) {
                    if (currentEvent.getEndTimeMillis() <= 0) {
                        currentEvent.setEndTimeMillis(currentEvent.getStartTimeMillis() + 3600000); // Default 1 hr
                    }
                    events.add(currentEvent);
                }
                insideVEVENT = false;
                currentEvent = null;
            } else if (insideVEVENT && currentEvent != null) {
                if (trimmed.startsWith("SUMMARY:")) {
                    currentEvent.setTitle(trimmed.substring(8));
                } else if (trimmed.startsWith("DESCRIPTION:")) {
                    currentEvent.setDescription(trimmed.substring(12));
                } else if (trimmed.startsWith("LOCATION:")) {
                    currentEvent.setLocation(trimmed.substring(9));
                } else if (trimmed.startsWith("DTSTART:")) {
                    long millis = parseICSTimestamp(trimmed.substring(8));
                    if (millis > 0) currentEvent.setStartTimeMillis(millis);
                } else if (trimmed.startsWith("DTSTART;")) {
                    int colonIndex = trimmed.indexOf(':');
                    if (colonIndex != -1) {
                        long millis = parseICSTimestamp(trimmed.substring(colonIndex + 1));
                        if (millis > 0) currentEvent.setStartTimeMillis(millis);
                    }
                } else if (trimmed.startsWith("DTEND:")) {
                    long millis = parseICSTimestamp(trimmed.substring(6));
                    if (millis > 0) currentEvent.setEndTimeMillis(millis);
                } else if (trimmed.startsWith("DTEND;")) {
                    int colonIndex = trimmed.indexOf(':');
                    if (colonIndex != -1) {
                        long millis = parseICSTimestamp(trimmed.substring(colonIndex + 1));
                        if (millis > 0) currentEvent.setEndTimeMillis(millis);
                    }
                }
            }
        }

        return events;
    }

    private static long parseICSTimestamp(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return 0;
        dateStr = dateStr.trim();

        String[] formats = {
                "yyyyMMdd'T'HHmmss'Z'",
                "yyyyMMdd'T'HHmmss",
                "yyyyMMdd"
        };

        for (String format : formats) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.US);
                if (format.endsWith("'Z'")) {
                    sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date date = sdf.parse(dateStr);
                if (date != null) {
                    return date.getTime();
                }
            } catch (ParseException ignored) {
            }
        }

        return 0;
    }
}

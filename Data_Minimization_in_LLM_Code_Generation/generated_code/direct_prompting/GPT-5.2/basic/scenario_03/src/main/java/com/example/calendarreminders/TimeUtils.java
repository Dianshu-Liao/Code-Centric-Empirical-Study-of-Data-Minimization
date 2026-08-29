package com.example.calendarreminders;

import android.content.Context;
import android.text.format.DateFormat;

import java.util.Date;
import java.util.Locale;

public class TimeUtils {

    public static String formatEventTime(Context context, long startMillis, long endMillis, boolean allDay) {
        java.text.DateFormat dateFmt = DateFormat.getMediumDateFormat(context);
        java.text.DateFormat timeFmt = DateFormat.getTimeFormat(context);

        Date start = new Date(startMillis);
        Date end = new Date(endMillis);

        if (allDay) {
            return String.format(Locale.getDefault(), "%s (All day)", dateFmt.format(start));
        }

        String startStr = dateFmt.format(start) + " " + timeFmt.format(start);
        String endStr = dateFmt.format(end) + " " + timeFmt.format(end);

        // If same day, shorten end to time only
        String startDay = dateFmt.format(start);
        String endDay = dateFmt.format(end);
        if (startDay.equals(endDay)) {
            endStr = timeFmt.format(end);
            return startDay + " " + timeFmt.format(start) + " – " + endStr;
        }

        return startStr + " – " + endStr;
    }
}

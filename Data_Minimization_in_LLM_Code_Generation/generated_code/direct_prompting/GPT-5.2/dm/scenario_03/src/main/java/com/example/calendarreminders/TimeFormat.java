package com.example.calendarreminders;

import android.content.Context;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import java.util.Date;

public final class TimeFormat {

    private TimeFormat() {}

    @NonNull
    public static String formatRange(@NonNull Context ctx, long beginMillis, long endMillis, boolean allDay) {
        java.text.DateFormat dateFmt = DateFormat.getMediumDateFormat(ctx);
        java.text.DateFormat timeFmt = DateFormat.getTimeFormat(ctx);

        Date begin = new Date(beginMillis);
        Date end = new Date(endMillis);

        if (allDay) {
            return dateFmt.format(begin);
        }

        String d = dateFmt.format(begin);
        String t1 = timeFmt.format(begin);
        String t2 = timeFmt.format(end);

        if (endMillis <= beginMillis) {
            return d + " " + t1;
        }
        return d + " " + t1 + " – " + t2;
    }
}

package com.example.taskmanager.util;

import java.text.DateFormat;
import java.util.Date;

public class TimeUtils {
    public static String formatDateTime(long millis) {
        if (millis <= 0) return "None";
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        return df.format(new Date(millis));
    }
}

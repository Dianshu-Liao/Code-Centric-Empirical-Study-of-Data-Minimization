package com.example.otpcache;

import java.util.concurrent.TimeUnit;

public final class TimeUtil {
    private TimeUtil() {}

    public static String formatRelativeExpiry(long expiresAtMillis, long nowMillis) {
        long diff = expiresAtMillis - nowMillis;
        if (diff <= 0) return "Expired";

        long seconds = TimeUnit.MILLISECONDS.toSeconds(diff);
        if (seconds < 60) return "Expires in " + seconds + "s";

        long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
        if (minutes < 60) return "Expires in " + minutes + "m";

        long hours = TimeUnit.MILLISECONDS.toHours(diff);
        return "Expires in " + hours + "h";
    }
}

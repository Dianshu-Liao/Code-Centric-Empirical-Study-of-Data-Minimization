package com.nearbyweather.app;

/**
 * Maps WMO weather codes to human-readable conditions and icon resource IDs.
 * Codes: https://open-meteo.com/en/docs
 */
public class WeatherIconMapper {

    /**
     * Returns a human-readable condition string for a WMO weather code.
     */
    public static String getCondition(int code) {
        switch (code) {
            case 0:  return "Clear sky";
            case 1:  return "Mainly clear";
            case 2:  return "Partly cloudy";
            case 3:  return "Overcast";
            case 45: case 48: return "Fog";
            case 51: case 53: case 55: return "Drizzle";
            case 61: case 63: case 65: return "Rain";
            case 71: case 73: case 75: case 77: return "Snow";
            case 80: case 81: case 82: return "Rain showers";
            case 85: case 86: return "Snow showers";
            case 95: return "Thunderstorm";
            case 96: case 99: return "Thunderstorm with hail";
            default: return "Unknown";
        }
    }

    /**
     * Returns the Unicode emoji character for a WMO weather code.
     */
    public static String getEmoji(int code) {
        switch (code) {
            case 0:  return "\u2600\uFE0F";   // ☀️
            case 1:  return "\uD83C\uDF24\uFE0F"; // 🌤️
            case 2:  return "\u26C5";           // ⛅
            case 3:  return "\u2601\uFE0F";     // ☁️
            case 45: case 48: return "\uD83C\uDF2B\uFE0F"; // 🌫️
            case 51: case 53: case 55: return "\uD83C\uDF26\uFE0F"; // 🌦️
            case 61: case 63: case 65: return "\uD83C\uDF27\uFE0F"; // 🌧️
            case 71: case 73: case 75: case 77: return "\uD83C\uDF28\uFE0F"; // 🌨️
            case 80: case 81: case 82: return "\uD83C\uDF27\uFE0F"; // 🌧️
            case 85: case 86: return "\uD83C\uDF28\uFE0F"; // 🌨️
            case 95: case 96: case 99: return "\u26C8\uFE0F";   // ⛈️
            default: return "\u2601\uFE0F";     // ☁️
        }
    }

    /**
     * Returns a short day-of-week label from a date string (e.g. "Mon").
     */
    public static String getDayLabel(String dateStr) {
        try {
            String[] parts = dateStr.split("-");
            int year  = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            int day   = Integer.parseInt(parts[2]);

            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(year, month - 1, day);

            java.util.Calendar today = java.util.Calendar.getInstance();
            today.set(java.util.Calendar.HOUR_OF_DAY, 0);
            today.set(java.util.Calendar.MINUTE, 0);
            today.set(java.util.Calendar.SECOND, 0);
            today.set(java.util.Calendar.MILLISECOND, 0);

            long diff = (cal.getTimeInMillis() - today.getTimeInMillis()) / 86400000L;
            if (diff == 0) return "Today";
            if (diff == 1) return "Tomorrow";

            return new java.text.SimpleDateFormat("EEE", java.util.Locale.US)
                    .format(cal.getTime());
        } catch (Exception e) {
            return dateStr;
        }
    }

    /**
     * Converts wind direction in degrees to compass direction.
     */
    public static String getWindDirection(int degrees) {
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return dirs[Math.round(degrees / 45f) % 8];
    }
}

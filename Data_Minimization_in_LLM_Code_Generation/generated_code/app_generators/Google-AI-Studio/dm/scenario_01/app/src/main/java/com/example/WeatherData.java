package com.example;

/**
 * Data model for nearby weather information.
 */
public class WeatherData {
    private final String locationLabel;
    private final double temperatureCelsius;
    private final String condition;
    private final double windSpeedKmH;
    private final long timestampMs;
    private final boolean isFromCache;

    public WeatherData(String locationLabel, double temperatureCelsius, String condition, double windSpeedKmH, long timestampMs, boolean isFromCache) {
        this.locationLabel = locationLabel;
        this.temperatureCelsius = temperatureCelsius;
        this.condition = condition;
        this.windSpeedKmH = windSpeedKmH;
        this.timestampMs = timestampMs;
        this.isFromCache = isFromCache;
    }

    public String getLocationLabel() {
        return locationLabel;
    }

    public double getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public String getCondition() {
        return condition;
    }

    public double getWindSpeedKmH() {
        return windSpeedKmH;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public boolean isFromCache() {
        return isFromCache;
    }
}

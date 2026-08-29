package com.example.nearbyweather.model;

public class WeatherResponse {
    private final double latitude;
    private final double longitude;
    private final double temperatureCelsius;
    private final double windSpeedKmh;
    private final int weatherCode;
    private final String fetchedAtIso;

    public WeatherResponse(
            double latitude,
            double longitude,
            double temperatureCelsius,
            double windSpeedKmh,
            int weatherCode,
            String fetchedAtIso
    ) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.temperatureCelsius = temperatureCelsius;
        this.windSpeedKmh = windSpeedKmh;
        this.weatherCode = weatherCode;
        this.fetchedAtIso = fetchedAtIso;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public double getWindSpeedKmh() {
        return windSpeedKmh;
    }

    public int getWeatherCode() {
        return weatherCode;
    }

    public String getFetchedAtIso() {
        return fetchedAtIso;
    }
}
